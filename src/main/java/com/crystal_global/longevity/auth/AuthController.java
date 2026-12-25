package com.crystal_global.longevity.auth;

import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.crystal_global.longevity.auth.dto.*;
import com.crystal_global.longevity.auth.session.SessionService;
import com.crystal_global.longevity.common.i18n.Language;
import com.crystal_global.longevity.user.dto.UpdateUserRequest;
import com.crystal_global.longevity.user.dto.UserResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/auth")
public class AuthController {

    private static final String PLATFORM_HEADER = "X-Client-Platform";

    private final AuthService authService;
    private final SessionService sessionService;

    public AuthController(AuthService authService, SessionService sessionService) {
        this.authService = authService;
        this.sessionService = sessionService;
    }

    @PostMapping("/otp/request")
    public OtpResponse requestOtp(@RequestBody OtpRequest body, Locale locale, HttpServletRequest request) {
        return authService.requestOtp(body.mobileNumber(), request.getRemoteAddr(), Language.from(locale));
    }

    @PostMapping("/otp/verify")
    public VerifyResponse verifyOtp(@Valid @RequestBody VerifyRequest body,
            @RequestHeader(name = PLATFORM_HEADER, required = false) String platform) {
        return authService.verifyOtp(body.mobileNumber(), body.code(), knownPlatform(platform));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse register(@Valid @RequestBody RegisterRequest body, Locale locale,
            @RequestHeader(name = PLATFORM_HEADER, required = false) String platform) {
        return authService.register(body, Language.from(locale), knownPlatform(platform));
    }

    @PostMapping("/refresh")
    public SessionResponse refresh(@Valid @RequestBody RefreshRequest body) {
        return sessionService.refresh(body.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest body) {
        sessionService.end(body.refreshToken());
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return authService.me(UUID.fromString(jwt.getSubject()));
    }

    @PatchMapping("/me")
    public UserResponse updateMe(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateUserRequest body) {
        return authService.updateMe(UUID.fromString(jwt.getSubject()), body);
    }

    private static String knownPlatform(String platform) {
        return "ios".equals(platform) || "android".equals(platform) ? platform : null;
    }
}
