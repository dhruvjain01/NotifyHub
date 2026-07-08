package com.notifyhub.scheduler;

import com.notifyhub.application.entity.Application;
import com.notifyhub.application.repository.ApplicationRepository;
import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.engine.NotificationEngine;
import com.notifyhub.notification.repository.NotificationRepository;
import com.notifyhub.security.ApplicationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class NotificationSchedulerService implements NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationSchedulerService.class);

    private static final int BATCH_LIMIT = 50;

    private final NotificationRepository notificationRepository;
    private final ApplicationRepository applicationRepository;
    private final NotificationEngine notificationEngine;
    private final ThreadPoolTaskExecutor taskExecutor;

    public NotificationSchedulerService(
            NotificationRepository notificationRepository,
            ApplicationRepository applicationRepository,
            NotificationEngine notificationEngine,
            @Qualifier("notificationTaskExecutor") ThreadPoolTaskExecutor taskExecutor) {
        this.notificationRepository = notificationRepository;
        this.applicationRepository = applicationRepository;
        this.notificationEngine = notificationEngine;
        this.taskExecutor = taskExecutor;
    }

    @Scheduled(fixedDelayString = "${notifyhub.scheduler.notification-poll-interval:5000}")
    public void processCreatedNotifications() {
        List<Notification> createdNotifications = notificationRepository.findCreatedDue(BATCH_LIMIT);

        if (createdNotifications.isEmpty()) {
            return;
        }

        log.info("Processing {} created notifications for immediate delivery", createdNotifications.size());

        for (Notification notification : createdNotifications) {
            ApplicationContext context = resolveApplicationContext(notification);
            if (context == null) {
                log.warn("Skipping notification {} — application {} not found",
                        notification.getId(), notification.getApplicationId());
                continue;
            }
            taskExecutor.execute(() -> {
                try {
                    notificationEngine.process(notification, context);
                } catch (Exception e) {
                    log.error("Unhandled error processing created notification {}: {}",
                            notification.getId(), e.getMessage(), e);
                }
            });
        }
    }

    @Scheduled(fixedDelayString = "${notifyhub.scheduler.scheduled-poll-interval:15000}")
    public void processScheduledNotifications() {
        List<Notification> dueNotifications = notificationRepository.findScheduledDue(BATCH_LIMIT);

        if (dueNotifications.isEmpty()) {
            return;
        }

        log.info("Processing {} scheduled notifications", dueNotifications.size());

        for (Notification notification : dueNotifications) {
            ApplicationContext context = resolveApplicationContext(notification);
            if (context == null) {
                log.warn("Skipping notification {} — application {} not found",
                        notification.getId(), notification.getApplicationId());
                continue;
            }
            taskExecutor.execute(() -> {
                try {
                    notificationEngine.process(notification, context);
                } catch (Exception e) {
                    log.error("Unhandled error processing scheduled notification {}: {}",
                            notification.getId(), e.getMessage(), e);
                }
            });
        }
    }

    @Scheduled(fixedDelayString = "${notifyhub.scheduler.retry-poll-interval:15000}")
    public void processRetries() {
        List<Notification> retryDue = notificationRepository.findRetryDue(BATCH_LIMIT);

        if (retryDue.isEmpty()) {
            return;
        }

        log.info("Processing {} retry notifications", retryDue.size());

        for (Notification notification : retryDue) {
            ApplicationContext context = resolveApplicationContext(notification);
            if (context == null) {
                log.warn("Skipping retry notification {} — application {} not found",
                        notification.getId(), notification.getApplicationId());
                continue;
            }
            taskExecutor.execute(() -> {
                try {
                    notificationEngine.process(notification, context);
                } catch (Exception e) {
                    log.error("Unhandled error processing retry notification {}: {}",
                            notification.getId(), e.getMessage(), e);
                }
            });
        }
    }

    @Scheduled(fixedDelayString = "${notifyhub.scheduler.cleanup-interval:3600000}")
    public void cleanupExpiredIdempotencyKeys() {
        log.info("Running idempotency key cleanup — removing keys with expiresAt < {}",
                Instant.now());
        // TODO: Wire to IdempotencyKeyRepository.deleteByExpiresAtBefore(Instant.now())
        // when the idempotency module is implemented.
        log.info("Idempotency key cleanup complete (no-op: idempotency module not yet implemented)");
    }

    @Override
    public void scheduleDelivery(Notification notification) {
        // The notification's scheduledAt field is already set.
        // The poller (processScheduledNotifications) will pick it up when due.
        log.debug("Notification {} scheduled for delivery at {}",
                notification.getId(), notification.getScheduledAt());
    }

    @Override
    public void scheduleRetry(Notification notification, Duration delay) {
        Instant nextRetryAt = Instant.now().plus(delay);
        notification.setNextRetryAt(nextRetryAt);
        notificationRepository.save(notification);
        log.debug("Notification {} scheduled for retry at {}", notification.getId(), nextRetryAt);
    }

    private ApplicationContext resolveApplicationContext(Notification notification) {
        Optional<Application> applicationOpt = applicationRepository.findById(notification.getApplicationId());
        if (applicationOpt.isEmpty()) {
            return null;
        }
        return ApplicationContext.fromApplication(applicationOpt.get());
    }
}

