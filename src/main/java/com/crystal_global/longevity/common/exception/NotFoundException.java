package com.crystal_global.longevity.common.exception;

public class NotFoundException extends ApiException {
    public NotFoundException(String detail) {
        super(CommonErrorCode.NOT_FOUND, detail);
    }
}
