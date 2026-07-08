package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public class IdempotencyConflictException extends PlatformException {

    public IdempotencyConflictException(String message) {
        super("IDEMPOTENCY_CONFLICT", HttpStatus.CONFLICT, message);
    }
}

