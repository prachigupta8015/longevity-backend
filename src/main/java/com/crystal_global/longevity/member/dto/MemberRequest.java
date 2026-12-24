package com.crystal_global.longevity.member.dto;

import java.time.LocalDate;

import com.crystal_global.longevity.member.Relationship;
import com.crystal_global.longevity.user.Gender;

import jakarta.validation.constraints.*;

/** To add or edit a member. An edit replaces all four fields. */
public record MemberRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Past LocalDate dateOfBirth,
        @NotNull Gender gender,
        @NotNull Relationship relationship
) {
}
