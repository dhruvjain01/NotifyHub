package com.notifyhub.provider.exception;

public class InvalidRecipientException extends ProviderException {

    public InvalidRecipientException(String message) {
        super(message);
    }

    public InvalidRecipientException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public boolean isRetryable() {
        return false;
    }
}

