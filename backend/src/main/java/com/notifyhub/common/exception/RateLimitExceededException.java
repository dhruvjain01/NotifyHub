package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class RateLimitExceededException extends PlatformException {

    private final long retryAfterSeconds;
    private final Map<String, Object> details;

    public RateLimitExceededException(String message, long retryAfterSeconds) {
        this(message, retryAfterSeconds, Map.of());
    }

    public RateLimitExceededException(String message, long retryAfterSeconds, Map<String, Object> details) {
        super("RATE_LIMIT_EXCEEDED", HttpStatus.TOO_MANY_REQUESTS, message);
        this.retryAfterSeconds = retryAfterSeconds;
        this.details = details;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}

