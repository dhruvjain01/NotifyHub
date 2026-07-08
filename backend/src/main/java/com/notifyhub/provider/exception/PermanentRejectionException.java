package com.notifyhub.provider.exception;

public class PermanentRejectionException extends ProviderException {

    public PermanentRejectionException(String message) {
        super(message);
    }

    public PermanentRejectionException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public boolean isRetryable() {
        return false;
    }
}

