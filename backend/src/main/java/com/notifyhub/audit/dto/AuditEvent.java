package com.notifyhub.audit.dto;

import com.notifyhub.audit.entity.ActorType;
import com.notifyhub.audit.entity.OperationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditEvent {

    private UUID actorId;
    private ActorType actorType;
    private OperationType operationType;
    private UUID applicationId;
    private String resourceType;
    private UUID resourceId;
    private Map<String, Object> changeSummary;
}
