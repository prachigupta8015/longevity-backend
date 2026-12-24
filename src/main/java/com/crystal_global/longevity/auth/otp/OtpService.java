package com.crystal_global.longevity.auth.otp;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.auth.AuthErrorCode;
import com.crystal_global.longevity.auth.AuthProperties;
import com.crystal_global.longevity.auth.SecretTokens;
import com.crystal_global.longevity.common.exception.ApiException;
import com.crystal_global.longevity.common.exception.CommonErrorCode;

/** Creates and checks the 6-digit SMS codes. */
@Service
public class OtpService {

    private final OtpCodeRepository otpCodes;
    private final AuthProperties properties;

    public OtpService(OtpCodeRepository otpCodes, AuthProperties properties) {
        this.otpCodes = otpCodes;
        this.properties = properties;
    }

    /** Returns the code to send. Limits are the same for known and unknown numbers. */
    @Transactional
    public String create(String mobileNumber, String ipAddress) {
        otpCodes.lockNumber(mobileNumber);
        checkLimits(mobileNumber, ipAddress);

        String code = SecretTokens.newSixDigitCode();
        otpCodes.save(new OtpCode(mobileNumber, hash(mobileNumber, code), ipAddress, properties.otp().ttl()));
        return code;
    }

    /** Fails unless this is the newest code for the number. A failure must still save the attempt count. */
    @Transactional(noRollbackFor = ApiException.class)
    public void use(String mobileNumber, String code) {
        otpCodes.lockNumber(mobileNumber); // so parallel guesses can't get past the attempt limit
        OtpCode latest = otpCodes.findFirstByMobileNumberOrderByCreatedAtDesc(mobileNumber)
                .filter(otp -> otp.isUsable(properties.otp().maxAttempts()))
                .orElseThrow(() -> new ApiException(AuthErrorCode.OTP_EXPIRED, "No usable code"));

        if (!SecretTokens.same(latest.getCodeHash(), hash(mobileNumber, code))) {
            latest.countWrongAttempt();
            throw new ApiException(AuthErrorCode.OTP_INVALID, "Wrong code");
        }
        latest.consume();
    }

    @Transactional
    public void deleteOld() {
        otpCodes.deleteCreatedBefore(Instant.now().minus(Duration.ofDays(1)));
    }

    private void checkLimits(String mobileNumber, String ipAddress) {
        AuthProperties.Otp limits = properties.otp();
        Instant now = Instant.now();

        boolean tooSoon = otpCodes.findFirstByMobileNumberOrderByCreatedAtDesc(mobileNumber)
                .filter(latest -> !latest.isConsumed()) // signing in again right after a logout is fine
                .filter(latest -> latest.getCreatedAt().plus(limits.resendAfter()).isAfter(now))
                .isPresent();
        if (tooSoon) {
            throw new ApiException(AuthErrorCode.OTP_RESEND_TOO_SOON, "Resend asked too soon");
        }

        Instant hourAgo = now.minus(Duration.ofHours(1));
        if (otpCodes.countByMobileNumberAndCreatedAtAfter(mobileNumber, hourAgo) >= limits.maxPerNumberPerHour()
                || otpCodes.countByIpAddressAndCreatedAtAfter(ipAddress, hourAgo) >= limits.maxPerIpPerHour()) {
            throw new ApiException(CommonErrorCode.TOO_MANY_REQUESTS, "Hourly SMS limit reached");
        }
    }

    private String hash(String mobileNumber, String code) {
        return SecretTokens.hash(mobileNumber + ":" + code, properties.otpSecret());
    }
}
