package com.notifyhub.notification.dto;

import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {

    private UUID id;
    private NotificationStatus status;
    private NotificationPriority priority;
    private Instant scheduledAt;
    private Instant createdAt;
}
