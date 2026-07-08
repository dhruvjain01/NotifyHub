package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

import java.util.List;

public class InvalidTemplateVarsException extends PlatformException {

    private final List<String> missingVariables;

    public InvalidTemplateVarsException(String message, List<String> missingVariables) {
        super("INVALID_TEMPLATE_VARS", HttpStatus.BAD_REQUEST, message);
        this.missingVariables = missingVariables;
    }

    public List<String> getMissingVariables() {
        return missingVariables;
    }
}

