package com.crystal_global.longevity.common.i18n;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.stereotype.Component;

/** Reads texts from messages.properties (English) and messages_ar.properties (Arabic). */
@Component
public class Messages {

    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    private final MessageSource messageSource;

    public Messages(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public LocalizedText get(String key, Object... args) {
        return new LocalizedText(
                messageSource.getMessage(key, args, Locale.ENGLISH),
                messageSource.getMessage(key, args, ARABIC));
    }

    /** One language only, for texts we send out ourselves (SMS, email). */
    public String get(Language language, String key, Object... args) {
        return messageSource.getMessage(key, args, language == Language.AR ? ARABIC : Locale.ENGLISH);
    }

    /** For validation errors, which carry their own list of keys to try. */
    public LocalizedText get(MessageSourceResolvable resolvable) {
        return new LocalizedText(
                messageSource.getMessage(resolvable, Locale.ENGLISH),
                messageSource.getMessage(resolvable, ARABIC));
    }
}
