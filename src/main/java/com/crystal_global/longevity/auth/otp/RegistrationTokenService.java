package com.crystal_global.longevity.auth.otp;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.auth.AuthErrorCode;
import com.crystal_global.longevity.auth.AuthProperties;
import com.crystal_global.longevity.auth.SecretTokens;
import com.crystal_global.longevity.common.exception.ApiException;

/** Remembers that a new number was verified while its owner fills in the sign-up form. */
@Service
public class RegistrationTokenService {

    private final RegistrationTokenRepository registrationTokens;
    private final AuthProperties properties;

    public RegistrationTokenService(RegistrationTokenRepository registrationTokens, AuthProperties properties) {
        this.registrationTokens = registrationTokens;
        this.properties = properties;
    }

    @Transactional
    public String create(String mobileNumber) {
        registrationTokens.deleteForNumber(mobileNumber); // only the newest one works
        String token = SecretTokens.newToken();
        registrationTokens.save(new RegistrationToken(
                mobileNumber, SecretTokens.hash(token), Instant.now().plus(properties.registrationTtl())));
        return token;
    }

    /** Works once. Returns the verified mobile number. */
    @Transactional
    public String use(String token) {
        RegistrationToken found = registrationTokens
                .findByTokenHashAndExpiresAtAfter(SecretTokens.hash(token), Instant.now())
                .orElseThrow(() -> new ApiException(
                        AuthErrorCode.REGISTRATION_EXPIRED, "Unknown or expired registration token"));
        registrationTokens.delete(found);
        return found.getMobileNumber();
    }

    @Transactional
    public void deleteOld() {
        registrationTokens.deleteExpired(Instant.now());
    }
}
