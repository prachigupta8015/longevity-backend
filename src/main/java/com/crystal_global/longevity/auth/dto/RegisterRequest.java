package com.crystal_global.longevity.auth.dto;

import java.time.LocalDate;

import com.crystal_global.longevity.user.Gender;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank String registrationToken,
        @NotBlank @Size(max = 100) String name,
        @NotNull @Past LocalDate dateOfBirth,
        @NotNull Gender gender,
        @NotBlank @Size(max = 100) String city
) {
}
