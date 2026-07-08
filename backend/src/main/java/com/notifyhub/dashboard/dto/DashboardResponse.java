package com.notifyhub.dashboard.dto;

import com.notifyhub.application.dto.ApplicationResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardResponse {

    private List<ApplicationResponse> applications;
    private OverviewMetricsResponse overview;
    private List<ProviderHealthResponse> providerHealth;
}
