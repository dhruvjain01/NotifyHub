package com.notifyhub.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetricsResponse {

    private UUID applicationId;
    private long totalNotifications;
    private long deliveredCount;
    private long failedCount;
    private long retryingCount;
    private long queuedCount;
}
