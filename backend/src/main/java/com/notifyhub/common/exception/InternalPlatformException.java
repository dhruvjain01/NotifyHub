package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public class InternalPlatformException extends PlatformException {

    public InternalPlatformException(String message) {
        super("INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR, message);
    }

    public InternalPlatformException(String message, Throwable cause) {
        super("INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR, message, cause);
    }
}

