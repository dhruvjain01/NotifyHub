package com.notifyhub.notification.dto;

import com.notifyhub.notification.entity.NotificationPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchRequest {

    @NotBlank(message = "Template name is required")
    @Size(max = 128, message = "Template name must not exceed 128 characters")
    private String templateName;

    @NotNull(message = "Recipients array is required")
    @Size(min = 1, max = 1000, message = "Recipients must contain 1-1000 entries")
    @Valid
    private List<BatchRecipient> recipients;

    private NotificationPriority priority;

    private Instant scheduledAt;
}
