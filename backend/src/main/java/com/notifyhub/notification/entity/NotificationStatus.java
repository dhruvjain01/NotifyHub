package com.notifyhub.notification.entity;

public enum NotificationStatus {
    CREATED,
    VALIDATED,
    QUEUED,
    PROCESSING,
    DELIVERED,
    FAILED,
    RETRYING,
    CANCELLED
}
