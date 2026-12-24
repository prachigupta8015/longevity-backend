package com.crystal_global.longevity.auth.dto;

import com.crystal_global.longevity.user.dto.UserResponse;

public record SessionResponse(UserResponse user, Tokens tokens) implements VerifyResponse {

    /** @param expiresIn seconds until the access token stops working */
    public record Tokens(String accessToken, String refreshToken, String tokenType, long expiresIn) {
    }
}
