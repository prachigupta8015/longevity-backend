package com.crystal_global.longevity.auth;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.crystal_global.longevity.auth.otp.OtpService;
import com.crystal_global.longevity.auth.otp.RegistrationTokenService;
import com.crystal_global.longevity.auth.session.SessionService;

/** Deletes login data we no longer need, every night. */
@Component
public class AuthCleanupJob {

    private final OtpService otpService;
    private final RegistrationTokenService registrationTokens;
    private final SessionService sessionService;

    public AuthCleanupJob(OtpService otpService, RegistrationTokenService registrationTokens,
            SessionService sessionService) {
        this.otpService = otpService;
        this.registrationTokens = registrationTokens;
        this.sessionService = sessionService;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Riyadh")
    public void deleteOldLoginData() {
        otpService.deleteOld();
        registrationTokens.deleteOld();
        sessionService.deleteOld();
    }
}
