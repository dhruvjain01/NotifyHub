package com.notifyhub.provider.exception;

public class ProviderTemporaryException extends ProviderException {

    public ProviderTemporaryException(String message) {
        super(message);
    }

    public ProviderTemporaryException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public boolean isRetryable() {
        return true;
    }
}

