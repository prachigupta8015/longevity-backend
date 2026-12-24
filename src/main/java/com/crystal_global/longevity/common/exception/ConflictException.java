package com.crystal_global.longevity.common.exception;

public class ConflictException extends ApiException {
    public ConflictException(String detail) {
        super(CommonErrorCode.CONFLICT, detail);
    }
}
