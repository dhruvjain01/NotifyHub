package com.notifyhub.notification.ratelimit;

import com.notifyhub.security.ApplicationContext;

public interface RateLimiter {

    RateLimitResult check(ApplicationContext context, String recipient);
}

