package com.notifyhub.notification.ratelimit;

import com.notifyhub.common.exception.RateLimitExceededException;
import com.notifyhub.security.ApplicationContext;
import com.notifyhub.security.ApplicationContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);

    private static final String NOTIFICATIONS_PATH = "/api/v1/notifications";
    private static final String HEADER_RATE_LIMIT_LIMIT = "X-RateLimit-Limit";
    private static final String HEADER_RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";
    private static final String HEADER_RATE_LIMIT_RESET = "X-RateLimit-Reset";

    private final RateLimitCounterRepository counterRepository;

    public RateLimitInterceptor(RateLimitCounterRepository counterRepository) {
        this.counterRepository = counterRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // Only apply rate limit check to POST /api/v1/notifications
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String requestUri = request.getRequestURI();
        if (!NOTIFICATIONS_PATH.equals(requestUri)) {
            return true;
        }

        ApplicationContext context = ApplicationContextHolder.get();
        if (context == null) {
            // No application context resolved yet — let the request proceed
            // (the authentication filter will reject unauthenticated requests)
            return true;
        }

        Instant now = Instant.now();
        Instant windowStart = now.truncatedTo(ChronoUnit.HOURS);
        long retryAfterSeconds = computeRetryAfterSeconds(now, windowStart);

        // Read current app-level count without incrementing
        int currentCount = counterRepository
                .findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                        context.applicationId(),
                        CounterType.APPLICATION,
                        context.applicationId().toString(),
                        windowStart)
                .map(RateLimitCounter::getCount)
                .orElse(0);

        int appLimit = context.rateLimitPerHour();
        if (currentCount >= appLimit) {
            log.warn("Rate limit exceeded for application {} ({}/{})",
                    context.applicationId(), currentCount, appLimit);
            throw new RateLimitExceededException(
                    "Application rate limit exceeded. Try again later.",
                    retryAfterSeconds,
                    Map.of(
                            "limitType", "application",
                            "limit", appLimit,
                            "windowResetSeconds", retryAfterSeconds
                    )
            );
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        ApplicationContext context = ApplicationContextHolder.get();
        if (context == null) {
            return;
        }

        Instant now = Instant.now();
        Instant windowStart = now.truncatedTo(ChronoUnit.HOURS);
        long resetSeconds = computeRetryAfterSeconds(now, windowStart);

        int appLimit = context.rateLimitPerHour();

        // Read current count for remaining calculation
        int currentCount = counterRepository
                .findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                        context.applicationId(),
                        CounterType.APPLICATION,
                        context.applicationId().toString(),
                        windowStart)
                .map(RateLimitCounter::getCount)
                .orElse(0);

        int remaining = Math.max(0, appLimit - currentCount);

        response.setIntHeader(HEADER_RATE_LIMIT_LIMIT, appLimit);
        response.setIntHeader(HEADER_RATE_LIMIT_REMAINING, remaining);
        response.setHeader(HEADER_RATE_LIMIT_RESET, String.valueOf(resetSeconds));
    }

    private long computeRetryAfterSeconds(Instant now, Instant windowStart) {
        Instant nextWindow = windowStart.plus(1, ChronoUnit.HOURS);
        return Duration.between(now, nextWindow).getSeconds();
    }
}

