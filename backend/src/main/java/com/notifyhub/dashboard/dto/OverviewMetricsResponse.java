package com.notifyhub.dashboard.dto;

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
public class OverviewMetricsResponse {

    private long totalApplications;
    private long totalNotifications;
    private long deliveredCount;
    private long failedCount;
}
