package com.crystal_global.longevity.consent;

import org.springframework.http.HttpStatus;

import com.crystal_global.longevity.common.exception.ErrorCode;

public enum ConsentErrorCode implements ErrorCode {
    CONSENT_REQUIRED(HttpStatus.FORBIDDEN),
    CONSENT_TEXT_CHANGED(HttpStatus.CONFLICT),
    CANNOT_WITHDRAW_DISCLAIMER(HttpStatus.CONFLICT);

    private final HttpStatus status;

    ConsentErrorCode(HttpStatus status) {
        this.status = status;
    }

    @Override
    public HttpStatus status() {
        return status;
    }
}
