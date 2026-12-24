package com.crystal_global.longevity.user.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.crystal_global.longevity.user.Role;
import com.crystal_global.longevity.user.User;

public record UserResponse(
        UUID id,
        String phoneNumber,
        String fullName,
        String email,
        LocalDate dateOfBirth,
        Role role,
        Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getPhoneNumber(),
                user.getFullName(),
                user.getEmail(),
                user.getDateOfBirth(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}