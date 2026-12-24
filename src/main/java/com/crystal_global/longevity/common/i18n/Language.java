package com.crystal_global.longevity.common.i18n;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum Language {
    @JsonProperty("en") EN,
    @JsonProperty("ar") AR;

    /** From the Accept-Language header; anything but Arabic is English. */
    public static Language from(Locale locale) {
        return "ar".equals(locale.getLanguage()) ? AR : EN;
    }
}
