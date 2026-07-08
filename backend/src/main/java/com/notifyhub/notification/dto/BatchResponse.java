package com.notifyhub.notification.dto;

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
public class BatchResponse {

    private UUID batchId;
    private int totalRecipients;
    private int accepted;
    private int rejected;
    private String status;
    private Instant createdAt;
}
