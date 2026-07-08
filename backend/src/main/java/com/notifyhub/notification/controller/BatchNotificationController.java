package com.notifyhub.notification.controller;

import com.notifyhub.notification.dto.BatchRequest;
import com.notifyhub.notification.dto.BatchResponse;
import com.notifyhub.notification.dto.BatchStatusResponse;
import com.notifyhub.notification.service.BatchNotificationService;
import com.notifyhub.security.ApplicationContext;
import com.notifyhub.security.ApplicationContextHolder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications/batch")
@Tag(name = "Batch Notifications", description = "Batch notification submission and status tracking")
@SecurityRequirement(name = "ApiKey")
public class BatchNotificationController {

    private final BatchNotificationService batchNotificationService;

    public BatchNotificationController(BatchNotificationService batchNotificationService) {
        this.batchNotificationService = batchNotificationService;
    }

    @PostMapping
    @Operation(summary = "Submit batch notification", description = "Submit a notification to multiple recipients in a single request")
    public ResponseEntity<BatchResponse> submitBatch(
            @Valid @RequestBody BatchRequest request,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey) {
        ApplicationContext context = ApplicationContextHolder.get();
        UUID applicationId = context.applicationId();

        BatchResponse response = batchNotificationService.submitBatch(applicationId, request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/{batchId}/status")
    @Operation(summary = "Get batch status", description = "Retrieve the aggregate status of a batch submission")
    public ResponseEntity<BatchStatusResponse> getBatchStatus(
            @PathVariable UUID batchId) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();

        BatchStatusResponse response = batchNotificationService.getBatchStatus(batchId, applicationId);
        return ResponseEntity.ok(response);
    }
}
