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
public class ProviderHealthResponse {

    private String providerName;
    private String status;
    private double successRate;
    private int successCount;
    private int totalCount;
}
