package com.crystal_global.longevity.user.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.crystal_global.longevity.common.i18n.Language;
import com.crystal_global.longevity.user.Gender;
import com.crystal_global.longevity.user.User;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL) // the app treats these as optional, not null
public record UserResponse(
        UUID id,
        String name,
        String mobileNumber,
        String email,
        LocalDate dateOfBirth,
        Gender gender,
        String city,
        Language language
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getMobileNumber(),
                user.getEmail(),
                user.getDateOfBirth(),
                user.getGender(),
                user.getCity(),
                user.getLanguage());
    }
}
