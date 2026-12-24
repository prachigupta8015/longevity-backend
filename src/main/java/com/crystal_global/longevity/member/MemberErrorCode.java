package com.crystal_global.longevity.member;

import org.springframework.http.HttpStatus;

import com.crystal_global.longevity.common.exception.ErrorCode;

public enum MemberErrorCode implements ErrorCode {
    MEMBER_LIMIT_REACHED(HttpStatus.CONFLICT),
    CANNOT_REMOVE_ACCOUNT_HOLDER(HttpStatus.CONFLICT),
    INVALID_RELATIONSHIP(HttpStatus.BAD_REQUEST);

    private final HttpStatus status;

    MemberErrorCode(HttpStatus status) {
        this.status = status;
    }

    @Override
    public HttpStatus status() {
        return status;
    }
}
