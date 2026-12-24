package com.crystal_global.longevity.auth.otp;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface OtpCodeRepository extends JpaRepository<OtpCode, UUID> {

    /** Makes requests for the same number wait for each other until the transaction ends. */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtext(:mobileNumber))", nativeQuery = true)
    Integer lockNumber(String mobileNumber);

    Optional<OtpCode> findFirstByMobileNumberOrderByCreatedAtDesc(String mobileNumber);

    int countByMobileNumberAndCreatedAtAfter(String mobileNumber, Instant since);

    int countByIpAddressAndCreatedAtAfter(String ipAddress, Instant since);

    @Modifying
    @Query("DELETE FROM OtpCode c WHERE c.createdAt < :before")
    void deleteCreatedBefore(Instant before);
}
