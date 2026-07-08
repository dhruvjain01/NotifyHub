package com.notifyhub.notification.repository;

import com.notifyhub.notification.entity.NotificationStatus;

public interface StatusCountProjection {
    NotificationStatus getStatus();
    Long getCnt();
}

