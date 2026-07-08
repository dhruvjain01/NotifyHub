package com.notifyhub.scheduler;

import com.notifyhub.notification.entity.Notification;

import java.time.Duration;

public interface NotificationScheduler {

    void scheduleDelivery(Notification notification);

    void scheduleRetry(Notification notification, Duration delay);
}

