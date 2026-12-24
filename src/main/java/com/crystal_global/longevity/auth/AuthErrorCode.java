package com.crystal_global.longevity.auth;

import org.springframework.http.HttpStatus;

import com.crystal_global.longevity.common.exception.ErrorCode;

public enum AuthErrorCode implements ErrorCode {
    INVALID_MOBILE_NUMBER(HttpStatus.BAD_REQUEST),
    OTP_INVALID(HttpStatus.BAD_REQUEST),
    OTP_EXPIRED(HttpStatus.BAD_REQUEST),
    OTP_RESEND_TOO_SOON(HttpStatus.TOO_MANY_REQUESTS),
    REGISTRATION_EXPIRED(HttpStatus.BAD_REQUEST),
    ACCOUNT_EXISTS(HttpStatus.CONFLICT);

    private final HttpStatus status;

    AuthErrorCode(HttpStatus status) {
        this.status = status;
    }

    @Override
    public HttpStatus status() {
        return status;
    }
}
