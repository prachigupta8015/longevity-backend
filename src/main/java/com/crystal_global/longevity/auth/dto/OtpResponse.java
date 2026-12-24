package com.crystal_global.longevity.auth.dto;

/** Both in seconds. */
public record OtpResponse(long expiresIn, long resendIn) {
}
