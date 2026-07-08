package com.notifyhub.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notifyhub.audit.dto.AuditEvent;
import com.notifyhub.audit.entity.AuditLog;
import com.notifyhub.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class DatabaseAuditPublisher implements AuditPublisher {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(AuditEvent event) {
        AuditLog auditLog = AuditLog.builder()
                .actorId(event.getActorId())
                .actorType(event.getActorType())
                .operationType(event.getOperationType())
                .applicationId(event.getApplicationId())
                .resourceType(event.getResourceType())
                .resourceId(event.getResourceId())
                .changeSummary(serializeChangeSummary(event))
                .createdAt(Instant.now())
                .build();

        auditLogRepository.save(auditLog);
    }

    private String serializeChangeSummary(AuditEvent event) {
        if (event.getChangeSummary() == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(event.getChangeSummary());
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize change summary for audit event: {}", e.getMessage());
            return "{}";
        }
    }
}
