package com.notifyhub.notification.dto;

import com.notifyhub.notification.entity.NotificationPriority;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitNotificationRequest {

    @NotBlank(message = "Recipient email is required")
    @Email(message = "Recipient must be a valid email address")
    @Size(max = 255, message = "Recipient must not exceed 255 characters")
    private String recipient;

    @NotBlank(message = "Template name is required")
    @Size(max = 128, message = "Template name must not exceed 128 characters")
    private String templateName;

    @NotNull(message = "Variables are required")
    private Map<String, Object> variables;

    private NotificationPriority priority;

    private Instant scheduledAt;

    @Size(max = 128, message = "Idempotency key must not exceed 128 characters")
    private String idempotencyKey;
}
