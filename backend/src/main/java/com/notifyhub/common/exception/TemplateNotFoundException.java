package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public class TemplateNotFoundException extends PlatformException {

    public TemplateNotFoundException(String message) {
        super("TEMPLATE_NOT_FOUND", HttpStatus.BAD_REQUEST, message);
    }
}

