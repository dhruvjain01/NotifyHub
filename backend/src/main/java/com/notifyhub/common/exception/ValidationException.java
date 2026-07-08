package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class ValidationException extends PlatformException {

    private final Map<String, String> fieldErrors;

    public ValidationException(String message) {
        this(message, Map.of());
    }

    public ValidationException(String message, Map<String, String> fieldErrors) {
        super("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, message);
        this.fieldErrors = fieldErrors;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}

