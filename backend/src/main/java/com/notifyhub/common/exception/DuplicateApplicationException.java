package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public class DuplicateApplicationException extends PlatformException {

    public DuplicateApplicationException(String message) {
        super("DUPLICATE_APPLICATION", HttpStatus.CONFLICT, message);
    }
}

