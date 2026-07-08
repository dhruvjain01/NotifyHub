package com.notifyhub.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateConfigRequest {

    @Size(max = 50, message = "Preferred provider must not exceed 50 characters")
    private String preferredProvider;

    @Min(value = 1, message = "Rate limit per hour must be at least 1")
    private Integer rateLimitPerHour;

    @Min(value = 1, message = "Recipient rate limit per hour must be at least 1")
    private Integer recipientRateLimitPerHour;

    @Min(value = 1, message = "Max retry attempts must be at least 1")
    @Max(value = 10, message = "Max retry attempts must not exceed 10")
    private Integer maxRetryAttempts;

    @Min(value = 1, message = "Retry base delay must be at least 1 second")
    @Max(value = 3600, message = "Retry base delay must not exceed 3600 seconds")
    private Integer retryBaseDelaySecs;

    @Min(value = 1, message = "Retry backoff multiplier must be at least 1")
    @Max(value = 10, message = "Retry backoff multiplier must not exceed 10")
    private Double retryBackoffMultiplier;
}
