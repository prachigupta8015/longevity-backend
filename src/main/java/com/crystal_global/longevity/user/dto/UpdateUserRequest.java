package com.crystal_global.longevity.user.dto;

import com.crystal_global.longevity.common.i18n.Language;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Fields that are left out stay as they are. */
public record UpdateUserRequest(
        @Size(min = 1, max = 100) @Pattern(regexp = "(?s).*\\S.*") String city, // not only spaces
        Language language
) {
}
