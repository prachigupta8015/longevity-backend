package com.crystal_global.longevity.consent;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ConsentTextRepository extends JpaRepository<ConsentText, UUID> {

    /** The newest version for every purpose */
    @Query("""
            SELECT t FROM ConsentText t
            WHERE t.version = (SELECT max(o.version) FROM ConsentText o WHERE o.purpose = t.purpose)""")
    List<ConsentText> findCurrent();
}
