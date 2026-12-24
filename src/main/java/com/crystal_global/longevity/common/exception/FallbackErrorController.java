package com.crystal_global.longevity.common.exception;

import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.crystal_global.longevity.common.i18n.Messages;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;

/** Errors raised before a controller is reached (e.g. in a filter), in the same format. */
@RestController
public class FallbackErrorController implements ErrorController {

    private final Messages messages;

    public FallbackErrorController(Messages messages) {
        this.messages = messages;
    }

    @RequestMapping("${server.error.path:/error}")
    public ResponseEntity<ErrorResponse> error(HttpServletRequest request) {
        // No status means someone opened /error directly
        HttpStatus status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) instanceof Integer value
                ? HttpStatus.valueOf(value)
                : HttpStatus.NOT_FOUND;
        String code = CommonErrorCode.forStatus(status).name();
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(code, messages.get("error." + code), null));
    }
}
