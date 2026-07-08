package com.notifyhub.audit.dto;

import com.notifyhub.audit.entity.ActorType;
import com.notifyhub.audit.entity.OperationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogResponse {

    private UUID id;
    private UUID applicationId;
    private UUID actorId;
    private ActorType actorType;
    private OperationType operationType;
    private String resourceType;
    private UUID resourceId;
    private Map<String, Object> changeSummary;
    private Instant createdAt;
}
