package com.crystal_global.longevity.member;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Only for this package: other modules go through MemberService, which checks who owns the member. */
interface MemberRepository extends JpaRepository<Member, UUID> {

    /** The account holder comes first, because they are created with the account. */
    List<Member> findByUserIdAndRemovedAtIsNullOrderByCreatedAt(UUID userId);

    Optional<Member> findByIdAndUserIdAndRemovedAtIsNull(UUID id, UUID userId);

    int countByUserIdAndRelationshipNotAndRemovedAtIsNull(UUID userId, Relationship relationship);
}
