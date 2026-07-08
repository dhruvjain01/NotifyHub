package com.notifyhub.retry;

import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.provider.exception.InvalidRecipientException;
import com.notifyhub.provider.exception.ProviderAuthException;
import com.notifyhub.provider.exception.ProviderNetworkException;
import com.notifyhub.provider.exception.ProviderTemporaryException;
import com.notifyhub.provider.exception.ProviderTimeoutException;
import com.notifyhub.provider.exception.PermanentRejectionException;
import com.notifyhub.security.ApplicationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ExponentialBackoffRetryPolicyTest {

    private ExponentialBackoffRetryPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new ExponentialBackoffRetryPolicy();
    }

    // --- shouldRetry tests ---

    @Test
    void shouldRetry_retryableException_attemptsRemaining_returnsTrue() {
        Notification notification = buildNotification(1, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);
        ProviderTimeoutException failure = new ProviderTimeoutException("timeout");

        assertTrue(policy.shouldRetry(notification, failure, context));
    }

    @Test
    void shouldRetry_retryableException_attemptsExhausted_returnsFalse() {
        Notification notification = buildNotification(3, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        assertFalse(policy.shouldRetry(notification, failure, context));
    }

    @Test
    void shouldRetry_permanentException_returnsFalse() {
        Notification notification = buildNotification(1, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);
        InvalidRecipientException failure = new InvalidRecipientException("bad recipient");

        assertFalse(policy.shouldRetry(notification, failure, context));
    }

    @Test
    void shouldRetry_providerAuthException_returnsFalse() {
        Notification notification = buildNotification(1, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);
        ProviderAuthException failure = new ProviderAuthException("auth failed");

        assertFalse(policy.shouldRetry(notification, failure, context));
    }

    @Test
    void shouldRetry_permanentRejection_returnsFalse() {
        Notification notification = buildNotification(1, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);
        PermanentRejectionException failure = new PermanentRejectionException("rejected");

        assertFalse(policy.shouldRetry(notification, failure, context));
    }

    @Test
    void shouldRetry_nonProviderException_returnsFalse() {
        Notification notification = buildNotification(1, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);
        RuntimeException failure = new RuntimeException("unknown error");

        assertFalse(policy.shouldRetry(notification, failure, context));
    }

    @Test
    void shouldRetry_temporaryException_attemptsRemaining_returnsTrue() {
        Notification notification = buildNotification(2, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);
        ProviderTemporaryException failure = new ProviderTemporaryException("503 from provider");

        assertTrue(policy.shouldRetry(notification, failure, context));
    }

    // --- computeNextDelay tests ---

    @Test
    void computeNextDelay_firstAttempt_normalPriority_returnsBaseDelay() {
        // attempt=1: baseDelay * multiplier^(1-1) = 60 * 2^0 = 60s
        Notification notification = buildNotification(1, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(60), delay);
    }

    @Test
    void computeNextDelay_secondAttempt_normalPriority() {
        // attempt=2: baseDelay * multiplier^(2-1) = 60 * 2^1 = 120s
        Notification notification = buildNotification(2, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(120), delay);
    }

    @Test
    void computeNextDelay_thirdAttempt_normalPriority() {
        // attempt=3: baseDelay * multiplier^(3-1) = 60 * 2^2 = 240s
        Notification notification = buildNotification(3, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(3, 60, 2.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(240), delay);
    }

    @Test
    void computeNextDelay_highPriority_halvesDelay() {
        // attempt=1: 60 * 2^0 = 60s, then * 0.5 = 30s
        Notification notification = buildNotification(1, NotificationPriority.HIGH);
        ApplicationContext context = buildContext(3, 60, 2.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(30), delay);
    }

    @Test
    void computeNextDelay_lowPriority_doublesDelay() {
        // attempt=1: 60 * 2^0 = 60s, then * 2.0 = 120s
        Notification notification = buildNotification(1, NotificationPriority.LOW);
        ApplicationContext context = buildContext(3, 60, 2.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(120), delay);
    }

    @Test
    void computeNextDelay_capsAtMaxDelay() {
        // attempt=10, base=100, multiplier=3: 100 * 3^9 = 1_968_300 → capped at 3600s
        Notification notification = buildNotification(10, NotificationPriority.NORMAL);
        ApplicationContext context = buildContext(10, 100, 3.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(3600), delay);
    }

    @Test
    void computeNextDelay_lowPriority_cappedAtMaxAfterPriorityAdjustment() {
        // attempt=8, base=60, multiplier=2: 60 * 2^7 = 7680 → capped at 3600, then * 2.0 = 7200 → capped at 3600
        Notification notification = buildNotification(8, NotificationPriority.LOW);
        ApplicationContext context = buildContext(10, 60, 2.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(3600), delay);
    }

    @Test
    void computeNextDelay_highPriority_secondAttempt() {
        // attempt=2: 60 * 2^1 = 120s, then * 0.5 = 60s
        Notification notification = buildNotification(2, NotificationPriority.HIGH);
        ApplicationContext context = buildContext(3, 60, 2.0);

        Duration delay = policy.computeNextDelay(notification, context);

        assertEquals(Duration.ofSeconds(60), delay);
    }

    // --- helper methods ---

    private Notification buildNotification(int attemptCount, NotificationPriority priority) {
        return Notification.builder()
                .id(UUID.randomUUID())
                .applicationId(UUID.randomUUID())
                .templateId(UUID.randomUUID())
                .templateVersion(1)
                .recipient("test@example.com")
                .attemptCount(attemptCount)
                .priority(priority)
                .build();
    }

    private ApplicationContext buildContext(int maxRetryAttempts, int retryBaseDelaySecs, double retryBackoffMultiplier) {
        return new ApplicationContext(
                UUID.randomUUID(),
                "test-app",
                "noreply@test.com",
                "smtp",
                1000,
                10,
                maxRetryAttempts,
                retryBaseDelaySecs,
                retryBackoffMultiplier
        );
    }
}
