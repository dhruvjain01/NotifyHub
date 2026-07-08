package com.notifyhub.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchStatusResponse {

    private UUID batchId;
    private int totalCount;
    private Map<String, Long> statusCounts;
    private String overallStatus;
}
