package com.crystal_global.longevity.consent.dto;

import java.util.List;

import com.crystal_global.longevity.consent.ConsentPurpose;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Only the purposes that are sent change. */
public record ConsentRequest(@NotEmpty List<@NotNull @Valid Decision> decisions) {

    /** @param version of the text the patient was looking at */
    public record Decision(@NotNull ConsentPurpose purpose, @NotNull Integer version, @NotNull Boolean granted) {
    }
}
