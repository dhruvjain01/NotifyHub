package com.notifyhub.notification.idempotency;

public record IdempotencyResult(
        boolean isDuplicate,
        String responseBody,
        Integer responseStatus
) {

    public static IdempotencyResult proceed() {
        return new IdempotencyResult(false, null, null);
    }

    public static IdempotencyResult duplicate(String responseBody, int responseStatus) {
        return new IdempotencyResult(true, responseBody, responseStatus);
    }
}

