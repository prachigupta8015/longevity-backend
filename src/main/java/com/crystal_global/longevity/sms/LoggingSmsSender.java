package com.crystal_global.longevity.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Prints the SMS instead of sending it. Local only: codes must never reach real logs.
 * Without a real sender, the app refuses to start anywhere else.
 */
@Component
@Profile("local")
class LoggingSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingSmsSender.class);

    @Override
    public void send(String mobileNumber, String text) {
        log.info("SMS to {}: {}", mobileNumber, text);
    }
}
