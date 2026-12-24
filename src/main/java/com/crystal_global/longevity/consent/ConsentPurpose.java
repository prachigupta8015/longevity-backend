package com.crystal_global.longevity.consent;

import com.fasterxml.jackson.annotation.JsonProperty;

/** What a patient can agree to, in the order the app shows them. */
public enum ConsentPurpose {
    /** Without this one we may not store any health data. */
    @JsonProperty("service") SERVICE(true),
    /** Something to acknowledge rather than a choice, so it can't be taken back. */
    @JsonProperty("medicalDisclaimer") MEDICAL_DISCLAIMER(true),
    @JsonProperty("longTermStorage") LONG_TERM_STORAGE(false),
    @JsonProperty("aiInterpretation") AI_INTERPRETATION(false),
    @JsonProperty("familyData") FAMILY_DATA(false),
    @JsonProperty("wearables") WEARABLES(false),
    @JsonProperty("crossBorderTransfer") CROSS_BORDER_TRANSFER(false),
    @JsonProperty("marketing") MARKETING(false);

    private final boolean required;

    ConsentPurpose(boolean required) {
        this.required = required;
    }

    /** The app can't be used without it. */
    public boolean isRequired() {
        return required;
    }
}
