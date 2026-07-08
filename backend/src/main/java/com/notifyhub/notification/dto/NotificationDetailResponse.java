package com.notifyhub.notification.dto;

import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationDetailResponse {

    private UUID id;
    private UUID applicationId;
    private UUID templateId;
    private Integer templateVersion;
    private String recipient;
    private Map<String, Object> variables;
    private NotificationStatus status;
    private NotificationPriority priority;
    private Instant scheduledAt;
    private String idempotencyKey;
    private Integer attemptCount;
    private Instant nextRetryAt;
    private Instant createdAt;
    private Instant updatedAt;
}
