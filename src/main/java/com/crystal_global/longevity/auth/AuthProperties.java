package com.crystal_global.longevity.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The "app.auth" settings. */
@Validated
@ConfigurationProperties("app.auth")
public record AuthProperties(
        @NotNull @Size(min = 32) String jwtSecret, // signs access tokens
        @NotNull @Size(min = 32) String otpSecret, // scrambles stored SMS codes
        @DefaultValue("15m") Duration accessTokenTtl,
        @DefaultValue("30d") Duration sessionTtl, // counted from the last refresh
        @DefaultValue("15m") Duration registrationTtl,
        @DefaultValue Otp otp
) {
    public record Otp(
            @DefaultValue("5m") Duration ttl,
            @DefaultValue("30s") Duration resendAfter,
            @DefaultValue("5") int maxAttempts,
            @DefaultValue("5") int maxPerNumberPerHour,
            @DefaultValue("30") int maxPerIpPerHour
    ) {
    }
}
