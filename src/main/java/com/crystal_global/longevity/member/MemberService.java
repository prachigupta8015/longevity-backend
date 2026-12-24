package com.crystal_global.longevity.member;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.audit.AuditService;
import com.crystal_global.longevity.common.exception.ApiException;
import com.crystal_global.longevity.common.exception.CommonErrorCode;
import com.crystal_global.longevity.common.exception.NotFoundException;
import com.crystal_global.longevity.consent.ConsentPurpose;
import com.crystal_global.longevity.consent.ConsentService;
import com.crystal_global.longevity.member.dto.MemberRequest;
import com.crystal_global.longevity.member.dto.MemberResponse;
import com.crystal_global.longevity.user.User;
import com.crystal_global.longevity.user.UserRepository;

@Service
public class MemberService {

    static final int MAX_FAMILY_MEMBERS = 5; // not counting the account holder

    private final MemberRepository members;
    private final UserRepository users;
    private final ConsentService consentService;
    private final AuditService auditService;

    public MemberService(MemberRepository members, UserRepository users, ConsentService consentService,
            AuditService auditService) {
        this.members = members;
        this.users = users;
        this.consentService = consentService;
        this.auditService = auditService;
    }

    /**
     * Call this first in every endpoint that touches a member's data.
     * Someone else's member looks exactly like one that doesn't exist.
     */
    @Transactional(readOnly = true)
    public Member require(UUID userId, UUID memberId) {
        return members.findByIdAndUserIdAndRemovedAtIsNull(memberId, userId)
                .orElseThrow(() -> new NotFoundException("No such member in this account"));
    }

    /**
     * Like require, but for saving or calculating health data, which needs consent.
     * Reading what we already have doesn't: people may always see their own data.
     */
    @Transactional
    public Member requireForNewHealthData(UUID userId, UUID memberId) {
        lockUser(userId);
        Member member = require(userId, memberId);
        consentService.require(userId, ConsentPurpose.SERVICE);
        if (!member.isAccountHolder()) {
            consentService.require(userId, ConsentPurpose.FAMILY_DATA);
        }
        return member;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> list(UUID userId) {
        return members.findByUserIdAndRemovedAtIsNullOrderByCreatedAt(userId).stream()
                .map(MemberResponse::from)
                .toList();
    }

    /** Part of signing up. */
    @Transactional
    public void createAccountHolder(User user) {
        members.save(Member.accountHolder(user));
    }

    @Transactional
    public MemberResponse add(UUID userId, MemberRequest request) {
        if (request.relationship() == Relationship.SELF) {
            throw new ApiException(MemberErrorCode.INVALID_RELATIONSHIP, "An account has one holder");
        }
        lockUser(userId); // two requests at once must not both take the last place
        consentService.require(userId, ConsentPurpose.SERVICE, ConsentPurpose.FAMILY_DATA);
        if (members.countByUserIdAndRelationshipNotAndRemovedAtIsNull(userId, Relationship.SELF)
                >= MAX_FAMILY_MEMBERS) {
            throw new ApiException(MemberErrorCode.MEMBER_LIMIT_REACHED, "Already has the most family members");
        }
        Member member = members.save(new Member(userId, request.relationship(), request.name().strip(),
                request.dateOfBirth(), request.gender()));
        record(userId, "MEMBER_ADDED", member);
        return MemberResponse.from(member);
    }

    @Transactional
    public MemberResponse update(UUID userId, UUID memberId, MemberRequest request) {
        User user = lockUser(userId);
        Member member = require(userId, memberId);
        if (member.isAccountHolder() != (request.relationship() == Relationship.SELF)) {
            throw new ApiException(MemberErrorCode.INVALID_RELATIONSHIP, "Can't change who the account holder is");
        }
        String name = request.name().strip();
        member.update(request.relationship(), name, request.dateOfBirth(), request.gender());
        if (member.isAccountHolder()) { // the account shows the same details
            user.updateDetails(name, request.dateOfBirth(), request.gender());
        }
        record(userId, "MEMBER_UPDATED", member);
        return MemberResponse.from(member);
    }

    /** Hides the member. Their health data stays in the database. */
    @Transactional
    public void remove(UUID userId, UUID memberId) {
        lockUser(userId);
        Member member = require(userId, memberId);
        if (member.isAccountHolder()) {
            throw new ApiException(MemberErrorCode.CANNOT_REMOVE_ACCOUNT_HOLDER, "Tried to remove the account holder");
        }
        member.remove();
        record(userId, "MEMBER_REMOVED", member);
    }

    /** Changes to one account's members wait for each other until the transaction ends. */
    private User lockUser(UUID userId) {
        return users.findAndLockById(userId)
                .orElseThrow(() -> new ApiException(CommonErrorCode.UNAUTHENTICATED, "User no longer exists"));
    }

    private void record(UUID userId, String action, Member member) {
        auditService.record(userId, action, "MEMBER", member.getId().toString());
    }
}
