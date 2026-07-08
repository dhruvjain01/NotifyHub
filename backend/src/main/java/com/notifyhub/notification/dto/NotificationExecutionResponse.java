package com.notifyhub.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationExecutionResponse {

    private Integer attemptNumber;
    private String stepReached;
    private String outcome;
    private String failureReason;
    private String providerUsed;
    private Instant executedAt;
}
