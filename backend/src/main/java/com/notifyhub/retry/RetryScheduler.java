package com.notifyhub.retry;

import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationStatus;
import com.notifyhub.notification.repository.NotificationRepository;
import com.notifyhub.security.ApplicationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class RetryScheduler {

    private static final Logger log = LoggerFactory.getLogger(RetryScheduler.class);

    private final RetryPolicy retryPolicy;
    private final NotificationRepository notificationRepository;

    public RetryScheduler(RetryPolicy retryPolicy, NotificationRepository notificationRepository) {
        this.retryPolicy = retryPolicy;
        this.notificationRepository = notificationRepository;
    }

    public void scheduleRetry(Notification notification, Exception failure, ApplicationContext context) {
        if (!retryPolicy.shouldRetry(notification, failure, context)) {
            log.info("Retry exhausted for notification {}, marking as FAILED", notification.getId());
            markFailed(notification);
            return;
        }

        notification.setAttemptCount(notification.getAttemptCount() + 1);

        Duration delay = retryPolicy.computeNextDelay(notification, context);
        Instant nextRetryAt = Instant.now().plus(delay);

        notification.setStatus(NotificationStatus.RETRYING);
        notification.setNextRetryAt(nextRetryAt);
        notification.setUpdatedAt(Instant.now());

        notificationRepository.save(notification);

        log.info("Scheduled retry for notification {} at {} (attempt {})",
                notification.getId(), nextRetryAt, notification.getAttemptCount());
    }

    public void markFailed(Notification notification) {
        notification.setStatus(NotificationStatus.FAILED);
        notification.setUpdatedAt(Instant.now());

        notificationRepository.save(notification);

        log.info("Notification {} marked as permanently FAILED", notification.getId());
    }
}

