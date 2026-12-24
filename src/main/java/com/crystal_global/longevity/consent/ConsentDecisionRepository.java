package com.crystal_global.longevity.consent;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ConsentDecisionRepository extends JpaRepository<ConsentDecision, Long> {

    /** The newest decision for every purpose this user has decided on */
    @Query("""
            SELECT d FROM ConsentDecision d JOIN FETCH d.text
            WHERE d.id IN (SELECT max(o.id) FROM ConsentDecision o WHERE o.userId = :userId GROUP BY o.text.purpose)""")
    List<ConsentDecision> findLatest(UUID userId);
}
