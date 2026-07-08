package com.notifyhub.notification.ratelimit;

import com.notifyhub.security.ApplicationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseRateLimiterTest {

    @Mock
    private RateLimitCounterRepository counterRepository;

    private DatabaseRateLimiter rateLimiter;

    private static final UUID APP_ID = UUID.randomUUID();
    private static final int APP_LIMIT = 1000;

    @BeforeEach
    void setUp() {
        rateLimiter = new DatabaseRateLimiter(counterRepository);
    }

    private ApplicationContext createContext() {
        return new ApplicationContext(
                APP_ID,
                "TestApp",
                "sender@test.com",
                "smtp",
                APP_LIMIT,
                10,
                3,
                60,
                2.0
        );
    }

    @Test
    void checkBatchCapacity_noExistingCounter_allowsFullCapacity() {
        when(counterRepository.findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                eq(APP_ID), eq(CounterType.APPLICATION), eq(APP_ID.toString()), any(Instant.class)))
                .thenReturn(Optional.empty());

        RateLimitResult result = rateLimiter.checkBatchCapacity(createContext(), 500);

        assertThat(result.allowed()).isTrue();
        assertThat(result.remaining()).isEqualTo(APP_LIMIT);
        assertThat(result.limit()).isEqualTo(APP_LIMIT);
    }

    @Test
    void checkBatchCapacity_existingCounterWithEnoughCapacity_allowed() {
        RateLimitCounter counter = RateLimitCounter.builder()
                .applicationId(APP_ID)
                .counterType(CounterType.APPLICATION)
                .identifier(APP_ID.toString())
                .windowStart(Instant.now().truncatedTo(ChronoUnit.HOURS))
                .count(600)
                .build();

        when(counterRepository.findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                eq(APP_ID), eq(CounterType.APPLICATION), eq(APP_ID.toString()), any(Instant.class)))
                .thenReturn(Optional.of(counter));

        RateLimitResult result = rateLimiter.checkBatchCapacity(createContext(), 400);

        assertThat(result.allowed()).isTrue();
        assertThat(result.remaining()).isEqualTo(400);
        assertThat(result.limit()).isEqualTo(APP_LIMIT);
    }

    @Test
    void checkBatchCapacity_requestedCountExceedsRemaining_exceeded() {
        RateLimitCounter counter = RateLimitCounter.builder()
                .applicationId(APP_ID)
                .counterType(CounterType.APPLICATION)
                .identifier(APP_ID.toString())
                .windowStart(Instant.now().truncatedTo(ChronoUnit.HOURS))
                .count(800)
                .build();

        when(counterRepository.findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                eq(APP_ID), eq(CounterType.APPLICATION), eq(APP_ID.toString()), any(Instant.class)))
                .thenReturn(Optional.of(counter));

        RateLimitResult result = rateLimiter.checkBatchCapacity(createContext(), 201);

        assertThat(result.allowed()).isFalse();
        assertThat(result.limitType()).isEqualTo("application");
        assertThat(result.remaining()).isEqualTo(200);
        assertThat(result.limit()).isEqualTo(APP_LIMIT);
    }

    @Test
    void checkBatchCapacity_requestedCountExactlyEqualsRemaining_allowed() {
        RateLimitCounter counter = RateLimitCounter.builder()
                .applicationId(APP_ID)
                .counterType(CounterType.APPLICATION)
                .identifier(APP_ID.toString())
                .windowStart(Instant.now().truncatedTo(ChronoUnit.HOURS))
                .count(800)
                .build();

        when(counterRepository.findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                eq(APP_ID), eq(CounterType.APPLICATION), eq(APP_ID.toString()), any(Instant.class)))
                .thenReturn(Optional.of(counter));

        RateLimitResult result = rateLimiter.checkBatchCapacity(createContext(), 200);

        assertThat(result.allowed()).isTrue();
        assertThat(result.remaining()).isEqualTo(200);
        assertThat(result.limit()).isEqualTo(APP_LIMIT);
    }

    @Test
    void checkBatchCapacity_counterAtLimit_rejectsAnyBatch() {
        RateLimitCounter counter = RateLimitCounter.builder()
                .applicationId(APP_ID)
                .counterType(CounterType.APPLICATION)
                .identifier(APP_ID.toString())
                .windowStart(Instant.now().truncatedTo(ChronoUnit.HOURS))
                .count(APP_LIMIT)
                .build();

        when(counterRepository.findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                eq(APP_ID), eq(CounterType.APPLICATION), eq(APP_ID.toString()), any(Instant.class)))
                .thenReturn(Optional.of(counter));

        RateLimitResult result = rateLimiter.checkBatchCapacity(createContext(), 1);

        assertThat(result.allowed()).isFalse();
        assertThat(result.limitType()).isEqualTo("application");
        assertThat(result.remaining()).isEqualTo(0);
    }

    @Test
    void checkBatchCapacity_retryAfterSeconds_isPositive() {
        when(counterRepository.findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
                eq(APP_ID), eq(CounterType.APPLICATION), eq(APP_ID.toString()), any(Instant.class)))
                .thenReturn(Optional.empty());

        RateLimitResult result = rateLimiter.checkBatchCapacity(createContext(), 10);

        assertThat(result.retryAfterSeconds()).isGreaterThan(0);
        assertThat(result.retryAfterSeconds()).isLessThanOrEqualTo(3600);
    }
}
