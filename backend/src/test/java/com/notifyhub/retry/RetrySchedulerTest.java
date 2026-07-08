package com.notifyhub.retry;

import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.notification.entity.NotificationStatus;
import com.notifyhub.notification.repository.NotificationRepository;
import com.notifyhub.provider.exception.ProviderNetworkException;
import com.notifyhub.provider.exception.InvalidRecipientException;
import com.notifyhub.security.ApplicationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RetrySchedulerTest {

    @Mock
    private RetryPolicy retryPolicy;

    @Mock
    private NotificationRepository notificationRepository;

    private RetryScheduler retryScheduler;

    @BeforeEach
    void setUp() {
        retryScheduler = new RetryScheduler(retryPolicy, notificationRepository);
    }

    @Test
    void scheduleRetry_whenRetryable_setsStatusToRetrying() {
        Notification notification = buildNotification(1, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(true);
        when(retryPolicy.computeNextDelay(any(), any())).thenReturn(Duration.ofSeconds(60));
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.scheduleRetry(notification, failure, context);

        assertEquals(NotificationStatus.RETRYING, notification.getStatus());
    }

    @Test
    void scheduleRetry_whenRetryable_incrementsAttemptCount() {
        Notification notification = buildNotification(1, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(true);
        when(retryPolicy.computeNextDelay(any(), any())).thenReturn(Duration.ofSeconds(60));
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.scheduleRetry(notification, failure, context);

        assertEquals(2, notification.getAttemptCount());
    }

    @Test
    void scheduleRetry_whenRetryable_setsNextRetryAt() {
        Notification notification = buildNotification(1, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(true);
        when(retryPolicy.computeNextDelay(any(), any())).thenReturn(Duration.ofSeconds(120));
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Instant beforeSchedule = Instant.now();
        retryScheduler.scheduleRetry(notification, failure, context);
        Instant afterSchedule = Instant.now();

        assertNotNull(notification.getNextRetryAt());
        // nextRetryAt should be approximately now + 120 seconds
        assertTrue(notification.getNextRetryAt().isAfter(beforeSchedule.plusSeconds(119)));
        assertTrue(notification.getNextRetryAt().isBefore(afterSchedule.plusSeconds(121)));
    }

    @Test
    void scheduleRetry_whenRetryable_savesNotification() {
        Notification notification = buildNotification(1, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(true);
        when(retryPolicy.computeNextDelay(any(), any())).thenReturn(Duration.ofSeconds(60));
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.scheduleRetry(notification, failure, context);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(NotificationStatus.RETRYING, captor.getValue().getStatus());
    }

    @Test
    void scheduleRetry_whenRetryable_setsUpdatedAt() {
        Notification notification = buildNotification(1, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(true);
        when(retryPolicy.computeNextDelay(any(), any())).thenReturn(Duration.ofSeconds(60));
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Instant beforeSchedule = Instant.now();
        retryScheduler.scheduleRetry(notification, failure, context);

        assertNotNull(notification.getUpdatedAt());
        assertTrue(notification.getUpdatedAt().isAfter(beforeSchedule.minusMillis(1)));
    }

    @Test
    void scheduleRetry_whenExhausted_marksAsFailed() {
        Notification notification = buildNotification(3, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(false);
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.scheduleRetry(notification, failure, context);

        assertEquals(NotificationStatus.FAILED, notification.getStatus());
        assertNotNull(notification.getUpdatedAt());
    }

    @Test
    void scheduleRetry_whenNonRetryableFailure_marksAsFailed() {
        Notification notification = buildNotification(1, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        InvalidRecipientException failure = new InvalidRecipientException("bad email");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(false);
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.scheduleRetry(notification, failure, context);

        assertEquals(NotificationStatus.FAILED, notification.getStatus());
    }

    @Test
    void scheduleRetry_whenExhausted_doesNotIncrementAttemptCount() {
        Notification notification = buildNotification(3, NotificationStatus.PROCESSING);
        ApplicationContext context = buildContext(3);
        ProviderNetworkException failure = new ProviderNetworkException("network error");

        when(retryPolicy.shouldRetry(notification, failure, context)).thenReturn(false);
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.scheduleRetry(notification, failure, context);

        assertEquals(3, notification.getAttemptCount());
    }

    @Test
    void markFailed_setsStatusToFailed() {
        Notification notification = buildNotification(3, NotificationStatus.RETRYING);

        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.markFailed(notification);

        assertEquals(NotificationStatus.FAILED, notification.getStatus());
    }

    @Test
    void markFailed_setsUpdatedAt() {
        Notification notification = buildNotification(3, NotificationStatus.RETRYING);

        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Instant before = Instant.now();
        retryScheduler.markFailed(notification);

        assertNotNull(notification.getUpdatedAt());
        assertTrue(notification.getUpdatedAt().isAfter(before.minusMillis(1)));
    }

    @Test
    void markFailed_savesNotification() {
        Notification notification = buildNotification(3, NotificationStatus.RETRYING);

        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        retryScheduler.markFailed(notification);

        verify(notificationRepository).save(notification);
    }

    // --- helper methods ---

    private Notification buildNotification(int attemptCount, NotificationStatus status) {
        return Notification.builder()
                .id(UUID.randomUUID())
                .applicationId(UUID.randomUUID())
                .templateId(UUID.randomUUID())
                .templateVersion(1)
                .recipient("test@example.com")
                .attemptCount(attemptCount)
                .priority(NotificationPriority.NORMAL)
                .status(status)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private ApplicationContext buildContext(int maxRetryAttempts) {
        return new ApplicationContext(
                UUID.randomUUID(),
                "test-app",
                "noreply@test.com",
                "smtp",
                1000,
                10,
                maxRetryAttempts,
                60,
                2.0
        );
    }
}
