package com.crystal_global.longevity.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.crystal_global.longevity.common.i18n.LocalizedText;
import com.crystal_global.longevity.common.i18n.Messages;

/** Turns every exception into an ErrorResponse. The parent class covers Spring's own exceptions. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Messages messages;

    public GlobalExceptionHandler(Messages messages) {
        this.messages = messages;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApi(ApiException ex) {
        ErrorCode code = ex.getErrorCode();
        log.info("{}: {}", code.name(), ex.getMessage());
        return reply(code, code.status(), new HttpHeaders(), null);
    }

    @ExceptionHandler(AuthenticationException.class) // no access token, or a bad one
    public ResponseEntity<Object> handleUnauthenticated(AuthenticationException ex) {
        ErrorCode code = CommonErrorCode.UNAUTHENTICATED;
        return reply(code, code.status(), new HttpHeaders(), null);
    }

    @ExceptionHandler(AccessDeniedException.class) // signed in, but not allowed
    public ResponseEntity<Object> handleForbidden(AccessDeniedException ex) {
        ErrorCode code = CommonErrorCode.FORBIDDEN;
        return reply(code, code.status(), new HttpHeaders(), null);
    }

    @ExceptionHandler(Exception.class) // anything we didn't expect: log it, tell the app nothing
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        ErrorCode code = CommonErrorCode.INTERNAL_ERROR;
        return reply(code, code.status(), new HttpHeaders(), null);
    }

    @Override // @Valid failed on a request body
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, LocalizedText> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fields.putIfAbsent(e.getField(), messages.get(e)));
        return reply(CommonErrorCode.VALIDATION_FAILED, status, headers, fields);
    }

    @Override // every other Spring exception: unknown path, unreadable JSON, wrong method...
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Request failed", ex);
        }
        return reply(CommonErrorCode.forStatus(status), status, headers, null);
    }

    private ResponseEntity<Object> reply(
            ErrorCode code, HttpStatusCode status, HttpHeaders headers, Map<String, LocalizedText> fields) {
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON) // whatever the client asked for
                .body(new ErrorResponse(code.name(), messages.get("error." + code.name()), fields));
    }
}
