package com.notifyhub.retry;

import com.notifyhub.notification.entity.Notification;
import com.notifyhub.security.ApplicationContext;

import java.time.Duration;

public interface RetryPolicy {

    boolean shouldRetry(Notification notification, Exception failure, ApplicationContext context);

    Duration computeNextDelay(Notification notification, ApplicationContext context);
}

