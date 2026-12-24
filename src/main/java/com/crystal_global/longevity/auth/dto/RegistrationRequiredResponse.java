package com.crystal_global.longevity.auth.dto;

/** The number is verified but has no account yet: send the token with POST /v1/auth/register. */
public record RegistrationRequiredResponse(Registration registration) implements VerifyResponse {

    /** @param expiresIn seconds */
    public record Registration(String token, long expiresIn) {
    }
}
