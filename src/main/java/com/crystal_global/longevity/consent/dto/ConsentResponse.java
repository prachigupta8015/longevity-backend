package com.crystal_global.longevity.consent.dto;

import java.time.Instant;

import com.crystal_global.longevity.common.i18n.LocalizedText;
import com.crystal_global.longevity.consent.ConsentPurpose;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * @param granted   agreed to this version
 * @param decidedAt when they said yes or no to this version; absent = still to be asked
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ConsentResponse(
        ConsentPurpose purpose,
        boolean required,
        int version,
        LocalizedText title,
        LocalizedText text,
        boolean granted,
        Instant decidedAt
) {
}
