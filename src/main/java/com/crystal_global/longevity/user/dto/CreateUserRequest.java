package com.crystal_global.longevity.user.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.*;

public record CreateUserRequest(

        @NotBlank
        @Pattern(regexp = "^\\+9665\\d{8}$", message = "must be a Saudi mobile number like +9665XXXXXXXX")
        String phoneNumber,

        @NotBlank
        @Size(max = 100)
        String fullName,

        @Email
        String email,                 // optional

        @Past
        LocalDate dateOfBirth         // optional; must be in the past
) {}
