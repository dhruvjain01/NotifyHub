package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public class ApplicationDisabledException extends PlatformException {

    public ApplicationDisabledException(String message) {
        super("APPLICATION_DISABLED", HttpStatus.FORBIDDEN, message);
    }
}

