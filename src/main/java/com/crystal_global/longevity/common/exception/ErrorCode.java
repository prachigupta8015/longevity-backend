package com.crystal_global.longevity.common.exception;

import org.springframework.http.HttpStatus;

/**
 * A code the app can react to. Each module adds its own enum that implements this.
 * Every code needs an "error.CODE" text in both messages files.
 */
public interface ErrorCode {

    String name(); // enums already have this

    HttpStatus status();
}
