package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public class ProviderUnavailableException extends PlatformException {

    public ProviderUnavailableException(String message) {
        super("PROVIDER_UNAVAILABLE", HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    public ProviderUnavailableException(String message, Throwable cause) {
        super("PROVIDER_UNAVAILABLE", HttpStatus.SERVICE_UNAVAILABLE, message, cause);
    }
}

