package com.crystal_global.longevity.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record VerifyRequest(String mobileNumber, @NotBlank String code) {
}
