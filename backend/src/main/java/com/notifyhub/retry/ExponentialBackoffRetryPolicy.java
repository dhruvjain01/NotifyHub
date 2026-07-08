package com.notifyhub.retry;

import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.provider.exception.ProviderException;
import com.notifyhub.security.ApplicationContext;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ExponentialBackoffRetryPolicy implements RetryPolicy {

    private static final long MAX_DELAY_SECONDS = 3600L;

    @Override
    public boolean shouldRetry(Notification notification, Exception failure, ApplicationContext context) {
        if (!isRetryable(failure)) {
            return false;
        }
        return notification.getAttemptCount() < context.maxRetryAttempts();
    }

    @Override
    public Duration computeNextDelay(Notification notification, ApplicationContext context) {
        int baseDelay = context.retryBaseDelaySecs();
        double multiplier = context.retryBackoffMultiplier();
        int attemptCount = notification.getAttemptCount();

        // Formula: baseDelay * multiplier^(attemptCount - 1), capped at 3600s
        double rawDelay = baseDelay * Math.pow(multiplier, attemptCount - 1);
        long cappedDelay = Math.min((long) rawDelay, MAX_DELAY_SECONDS);

        // Apply priority multiplier
        double priorityMultiplier = getPriorityMultiplier(notification.getPriority());
        long adjustedDelay = (long) (cappedDelay * priorityMultiplier);

        // Ensure adjusted delay doesn't exceed the cap
        adjustedDelay = Math.min(adjustedDelay, MAX_DELAY_SECONDS);

        // Ensure minimum delay of 1 second
        adjustedDelay = Math.max(adjustedDelay, 1L);

        return Duration.ofSeconds(adjustedDelay);
    }

    private boolean isRetryable(Exception failure) {
        if (failure instanceof ProviderException providerException) {
            return providerException.isRetryable();
        }
        return false;
    }

    private double getPriorityMultiplier(NotificationPriority priority) {
        if (priority == null) {
            return 1.0;
        }
        return switch (priority) {
            case HIGH -> 0.5;
            case NORMAL -> 1.0;
            case LOW -> 2.0;
        };
    }
}

