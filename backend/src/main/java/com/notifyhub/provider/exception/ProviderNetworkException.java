package com.notifyhub.provider.exception;

public class ProviderNetworkException extends ProviderException {

    public ProviderNetworkException(String message) {
        super(message);
    }

    public ProviderNetworkException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public boolean isRetryable() {
        return true;
    }
}

