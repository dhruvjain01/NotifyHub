package com.notifyhub.notification.ratelimit;

public record RateLimitResult(
        boolean allowed,
        String limitType,
        long retryAfterSeconds,
        int limit,
        int remaining
) {

    public static RateLimitResult allowed(long retryAfterSeconds, int limit, int remaining) {
        return new RateLimitResult(true, null, retryAfterSeconds, limit, remaining);
    }

    public static RateLimitResult exceeded(String limitType, long retryAfterSeconds, int limit, int remaining) {
        return new RateLimitResult(false, limitType, retryAfterSeconds, limit, remaining);
    }
}

