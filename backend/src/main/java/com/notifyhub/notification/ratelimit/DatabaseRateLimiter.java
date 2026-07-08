package com.notifyhub.notification.ratelimit;

import com.notifyhub.security.ApplicationContext;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Component
public class DatabaseRateLimiter implements RateLimiter {

    private final RateLimitCounterRepository counterRepository;

    public DatabaseRateLimiter(RateLimitCounterRepository counterRepository) {
        this.counterRepository = counterRepository;
    }

    @Override
    public RateLimitResult check(ApplicationContext context, String recipient) {
        Instant now = Instant.now();
        Instant windowStart = now.truncatedTo(ChronoUnit.HOURS);
        long retryAfterSeconds = computeRetryAfterSeconds(now, windowStart);

        UUID applicationId = context.applicationId();

        // 1. Check application-level limit
        int appCount = counterRepository.incrementAndGetCount(
                UUID.randomUUID(),
                applicationId,
                CounterType.APPLICATION.name(),
                applicationId.toString(),
                windowStart
        );

        int appLimit = context.rateLimitPerHour();
        if (appCount > appLimit) {
            return RateLimitResult.exceeded(
                    "application",
                    retryAfterSeconds,
                    appLimit,
                    0
            );
        }

        // 2. Check recipient-level limit
        int recipientCount = counterRepository.incrementAndGetCount(
                UUID.randomUUID(),
                applicationId,
                CounterType.RECIPIENT.name(),
                recipient,
                windowStart
        );

        int recipientLimit = context.recipientRateLimitPerHour();
        if (recipientCount > recipientLimit) {
            return RateLimitResult.exceeded(
                    "recipient",
                    retryAfterSeconds,
                    recipientLimit,
                    appLimit - appCount
            );
        }

        // 3. Allowed — calculate remaining for app-level
        int remaining = appLimit - appCount;
        return RateLimitResult.allowed(retryAfterSeconds, appLimit, remaining);
    }

    public RateLimitResult checkBatchCapacity(ApplicationContext context, int requestedCount) {
        Instant now = Instant.now();
        Instant windowStart = now.truncatedTo(ChronoUnit.HOURS);
        long retryAfterSeconds = computeRetryAfterSeconds(now, windowStart);

        UUID applicationId = context.applicationId();
        int appLimit = context.rateLimitPerHour();

        // Read current counter without incrementing
        int currentCount = counterRepository
                .findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                        applicationId,
                        CounterType.APPLICATION,
                        applicationId.toString(),
                        windowStart)
                .map(RateLimitCounter::getCount)
                .orElse(0);

        int remaining = appLimit - currentCount;

        if (requestedCount > remaining) {
            return RateLimitResult.exceeded("application", retryAfterSeconds, appLimit, remaining);
        }

        return RateLimitResult.allowed(retryAfterSeconds, appLimit, remaining);
    }

    public void incrementBy(ApplicationContext context, int count) {
        Instant windowStart = Instant.now().truncatedTo(ChronoUnit.HOURS);
        UUID applicationId = context.applicationId();

        counterRepository.incrementAndGetCountBy(
                UUID.randomUUID(),
                applicationId,
                CounterType.APPLICATION.name(),
                applicationId.toString(),
                windowStart,
                count
        );
    }

    private long computeRetryAfterSeconds(Instant now, Instant windowStart) {
        Instant nextWindow = windowStart.plus(1, ChronoUnit.HOURS);
        return Duration.between(now, nextWindow).getSeconds();
    }
}

