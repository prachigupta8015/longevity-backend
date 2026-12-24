package com.crystal_global.longevity.common.exception;

import java.util.Map;

import com.crystal_global.longevity.common.i18n.LocalizedText;
import com.fasterxml.jackson.annotation.JsonInclude;

/** The body of every error reply. "fields" is only there for validation errors. */
public record ErrorResponse(
        String code,
        LocalizedText message,
        @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, LocalizedText> fields
) {
}
