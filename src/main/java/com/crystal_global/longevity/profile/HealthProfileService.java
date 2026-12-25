package com.crystal_global.longevity.profile;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.audit.AuditService;
import com.crystal_global.longevity.member.MemberService;
import com.crystal_global.longevity.profile.dto.HealthProfileRequest;
import com.crystal_global.longevity.profile.dto.HealthProfileResponse;

@Service
public class HealthProfileService {

    private final HealthProfileRepository profiles;
    private final MemberService memberService;
    private final AuditService auditService;

    public HealthProfileService(HealthProfileRepository profiles, MemberService memberService,
            AuditService auditService) {
        this.profiles = profiles;
        this.memberService = memberService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public HealthProfileResponse get(UUID userId, UUID memberId) {
        memberService.require(userId, memberId);
        return profiles.findById(memberId).map(HealthProfileResponse::from).orElse(HealthProfileResponse.EMPTY);
    }

    @Transactional
    public HealthProfileResponse save(UUID userId, UUID memberId, HealthProfileRequest request) {
        memberService.requireForNewHealthData(userId, memberId);
        HealthProfile profile = profiles.findById(memberId).orElseGet(() -> new HealthProfile(memberId));
        profile.update(request.heightCm(), request.weightKg(), request.bloodGroup());
        profiles.save(profile);
        auditService.record(userId, "HEALTH_PROFILE_UPDATED", "MEMBER", memberId.toString());
        return HealthProfileResponse.from(profile);
    }
}
