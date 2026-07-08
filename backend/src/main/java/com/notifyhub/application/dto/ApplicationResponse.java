package com.notifyhub.application.dto;

import com.notifyhub.application.entity.ApplicationStatus;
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
public class ApplicationResponse {

    private UUID id;
    private String name;
    private String description;
    private ApplicationStatus status;
    private String defaultSender;
    private String preferredProvider;
    private Integer rateLimitPerHour;
    private Integer recipientRateLimitPerHour;
    private Integer maxRetryAttempts;
    private Integer retryBaseDelaySecs;
    private Double retryBackoffMultiplier;
    private Instant createdAt;
    private Instant updatedAt;
}
