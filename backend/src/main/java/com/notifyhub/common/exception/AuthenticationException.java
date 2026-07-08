package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public class AuthenticationException extends PlatformException {

    public AuthenticationException(String message) {
        super("AUTHENTICATION_FAILED", HttpStatus.UNAUTHORIZED, message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super("AUTHENTICATION_FAILED", HttpStatus.UNAUTHORIZED, message, cause);
    }
}

