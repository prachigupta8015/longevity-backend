package com.crystal_global.longevity.auth;

import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.crystal_global.longevity.audit.AuditService;
import com.crystal_global.longevity.auth.dto.*;
import com.crystal_global.longevity.auth.otp.OtpService;
import com.crystal_global.longevity.auth.otp.RegistrationTokenService;
import com.crystal_global.longevity.auth.session.SessionService;
import com.crystal_global.longevity.common.exception.ApiException;
import com.crystal_global.longevity.common.exception.CommonErrorCode;
import com.crystal_global.longevity.common.i18n.Language;
import com.crystal_global.longevity.common.i18n.Messages;
import com.crystal_global.longevity.member.MemberService;
import com.crystal_global.longevity.sms.SmsSender;
import com.crystal_global.longevity.user.Role;
import com.crystal_global.longevity.user.User;
import com.crystal_global.longevity.user.UserRepository;
import com.crystal_global.longevity.user.dto.UpdateUserRequest;
import com.crystal_global.longevity.user.dto.UserResponse;

/** Patient sign-in: mobile number → SMS code → signed in, or sign up first. */
@Service
public class AuthService {

    private static final Pattern SAUDI_MOBILE = Pattern.compile("\\+9665\\d{8}");

    private final OtpService otpService;
    private final RegistrationTokenService registrationTokens;
    private final SessionService sessionService;
    private final UserRepository users;
    private final MemberService memberService;
    private final AuditService auditService;
    private final SmsSender smsSender;
    private final Messages messages;
    private final AuthProperties properties;

    public AuthService(OtpService otpService, RegistrationTokenService registrationTokens,
            SessionService sessionService, UserRepository users, MemberService memberService,
            AuditService auditService, SmsSender smsSender, Messages messages, AuthProperties properties) {
        this.otpService = otpService;
        this.registrationTokens = registrationTokens;
        this.sessionService = sessionService;
        this.users = users;
        this.memberService = memberService;
        this.auditService = auditService;
        this.smsSender = smsSender;
        this.messages = messages;
        this.properties = properties;
    }

    /**
     * Same reply for every valid number, so nobody can test who is a patient.
     * Not transactional: the database shouldn't wait for the SMS provider.
     */
    public OtpResponse requestOtp(String mobileNumber, String ipAddress, Language language) {
        checkMobileNumber(mobileNumber);
        String code = otpService.create(mobileNumber, ipAddress);
        AuthProperties.Otp otp = properties.otp();
        smsSender.send(mobileNumber, messages.get(language, "sms.OTP", code, otp.ttl().toMinutes()));
        return new OtpResponse(otp.ttl().toSeconds(), otp.resendAfter().toSeconds());
    }

    @Transactional(noRollbackFor = ApiException.class) // a wrong code must still be counted
    public VerifyResponse verifyOtp(String mobileNumber, String code, String platform) {
        checkMobileNumber(mobileNumber);
        otpService.use(mobileNumber, code);

        User user = users.findByMobileNumber(mobileNumber).orElse(null);
        if (user == null) {
            return new RegistrationRequiredResponse(new RegistrationRequiredResponse.Registration(
                    registrationTokens.create(mobileNumber), properties.registrationTtl().toSeconds()));
        }
        if (user.getRole() != Role.PATIENT) { // technicians and admins get their own sign-in
            throw new ApiException(CommonErrorCode.FORBIDDEN, "Not a patient account");
        }
        return sessionService.start(user, platform);
    }

    @Transactional
    public SessionResponse register(RegisterRequest request, Language language, String platform) {
        String mobileNumber = registrationTokens.use(request.registrationToken());
        if (users.findByMobileNumber(mobileNumber).isPresent()) { // signed up on another phone meanwhile
            throw new ApiException(AuthErrorCode.ACCOUNT_EXISTS, "Number already registered");
        }
        User user = users.save(User.patient(mobileNumber, request.name().strip(), request.dateOfBirth(),
                request.gender(), request.city().strip(), language));
        memberService.createAccountHolder(user);
        auditService.record(user.getId(), "USER_REGISTERED", "USER", user.getId().toString());
        return sessionService.start(user, platform);
    }

    @Transactional(readOnly = true)
    public UserResponse me(UUID userId) {
        return users.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new ApiException(CommonErrorCode.UNAUTHENTICATED, "User no longer exists"));
    }

    /** Name, date of birth and gender are edited through the account holder's member. */
    @Transactional
    public UserResponse updateMe(UUID userId, UpdateUserRequest request) {
        User user = users.findAndLockById(userId)
                .orElseThrow(() -> new ApiException(CommonErrorCode.UNAUTHENTICATED, "User no longer exists"));
        user.updateSettings(request.city() == null ? null : request.city().strip(), request.language());
        auditService.record(userId, "USER_UPDATED", "USER", userId.toString());
        return UserResponse.from(user);
    }

    private void checkMobileNumber(String mobileNumber) {
        if (mobileNumber == null || !SAUDI_MOBILE.matcher(mobileNumber).matches()) {
            throw new ApiException(AuthErrorCode.INVALID_MOBILE_NUMBER, "Not a Saudi mobile number");
        }
    }
}
