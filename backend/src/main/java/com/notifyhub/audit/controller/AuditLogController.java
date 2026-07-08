package com.notifyhub.audit.controller;

import com.notifyhub.application.service.ApplicationService;
import com.notifyhub.audit.AuditContext;
import com.notifyhub.audit.dto.AuditLogResponse;
import com.notifyhub.audit.entity.AuditLog;
import com.notifyhub.audit.entity.OperationType;
import com.notifyhub.audit.repository.AuditLogRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/audit")
@Tag(name = "Audit Logs", description = "Admin endpoints for viewing audit logs scoped to the user's applications")
@SecurityRequirement(name = "BearerAuth")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;
    private final ApplicationService applicationService;
    private final ObjectMapper objectMapper;

    public AuditLogController(AuditLogRepository auditLogRepository,
                              ApplicationService applicationService,
                              ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.applicationService = applicationService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    @Operation(summary = "List audit logs", description = "List audit logs scoped to the current user's applications, with optional filters and pagination")
    public ResponseEntity<Page<AuditLogResponse>> listAuditLogs(
            @RequestParam(required = false) UUID applicationId,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        size = Math.min(size, 200);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        // Get the current user's owned application IDs
        List<UUID> ownedAppIds = applicationService.getOwnedApplicationIds();
        UUID currentUserId = AuditContext.currentAdminId();

        // If filtering by applicationId, verify it's owned by the current user
        if (applicationId != null && !applicationService.isOwnedByCurrentUser(applicationId)) {
            return ResponseEntity.ok(Page.empty(pageable));
        }

        Page<AuditLog> auditLogs;

        if (applicationId != null && from != null && to != null) {
            auditLogs = auditLogRepository.findByApplicationIdAndCreatedAtBetween(applicationId, from, to, pageable);
        } else if (applicationId != null) {
            auditLogs = auditLogRepository.findByApplicationId(applicationId, pageable);
        } else if (operationType != null) {
            OperationType opType = OperationType.valueOf(operationType);
            // Scope to owned apps + user's own actor entries
            auditLogs = auditLogRepository.findByOperationTypeAndApplicationIdInOrActorId(
                    opType, ownedAppIds, currentUserId, pageable);
        } else if (from != null && to != null) {
            auditLogs = auditLogRepository.findByCreatedAtBetweenAndApplicationIdInOrActorId(
                    from, to, ownedAppIds, currentUserId, pageable);
        } else {
            // Default: show audit logs for the user's applications or where user is the actor
            auditLogs = auditLogRepository.findByApplicationIdInOrActorId(ownedAppIds, currentUserId, pageable);
        }

        Page<AuditLogResponse> response = auditLogs.map(this::toResponse);
        return ResponseEntity.ok(response);
    }

    private AuditLogResponse toResponse(AuditLog auditLog) {
        Map<String, Object> parsedSummary = null;
        if (auditLog.getChangeSummary() != null && !auditLog.getChangeSummary().isBlank()) {
            try {
                parsedSummary = objectMapper.readValue(auditLog.getChangeSummary(), new TypeReference<>() {});
            } catch (Exception e) {
                // If parsing fails, ignore
            }
        }

        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .applicationId(auditLog.getApplicationId())
                .actorId(auditLog.getActorId())
                .actorType(auditLog.getActorType())
                .operationType(auditLog.getOperationType())
                .resourceType(auditLog.getResourceType())
                .resourceId(auditLog.getResourceId())
                .changeSummary(parsedSummary)
                .createdAt(auditLog.getCreatedAt())
                .build();
    }
}
