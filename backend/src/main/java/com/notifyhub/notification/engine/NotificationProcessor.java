package com.notifyhub.notification.engine;

import com.notifyhub.notification.entity.Notification;
import com.notifyhub.security.ApplicationContext;

public interface NotificationProcessor {

    void process(Notification notification, ApplicationContext context);
}

