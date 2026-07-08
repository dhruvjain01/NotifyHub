package com.notifyhub.notification.controller;

import com.notifyhub.notification.dto.DryRunResponse;
import com.notifyhub.notification.dto.NotificationDetailResponse;
import com.notifyhub.notification.dto.NotificationExecutionResponse;
import com.notifyhub.notification.dto.NotificationResponse;
import com.notifyhub.notification.dto.SubmitNotificationRequest;
import com.notifyhub.notification.service.NotificationService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Platform API endpoints for notification submission and management")
@SecurityRequirement(name = "ApiKey")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    @Operation(summary = "Submit notification", description = "Submit a notification for immediate or scheduled delivery")
    public ResponseEntity<NotificationResponse> submitNotification(
            @Valid @RequestBody SubmitNotificationRequest request,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey) {
        ApplicationContext context = ApplicationContextHolder.get();
        UUID applicationId = context.applicationId();

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            request.setIdempotencyKey(idempotencyKey);
        }

        NotificationResponse response = notificationService.submitNotification(applicationId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/dry-run")
    @Operation(summary = "Dry run notification", description = "Validate and preview a notification without sending")
    public ResponseEntity<DryRunResponse> dryRun(
            @Valid @RequestBody SubmitNotificationRequest request) {
        ApplicationContext context = ApplicationContextHolder.get();
        UUID applicationId = context.applicationId();
        String senderAddress = context.senderAddress();

        DryRunResponse response = notificationService.dryRun(applicationId, request, senderAddress);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get notification status", description = "Retrieve the current status and details of a notification")
    public ResponseEntity<NotificationDetailResponse> getNotification(@PathVariable UUID id) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        NotificationDetailResponse response = notificationService.getNotification(id, applicationId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Get execution history", description = "Retrieve the execution history of a notification")
    public ResponseEntity<List<NotificationExecutionResponse>> getNotificationHistory(@PathVariable UUID id) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        List<NotificationExecutionResponse> history = notificationService.getNotificationHistory(id, applicationId);
        return ResponseEntity.ok(history);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel notification", description = "Cancel a scheduled notification")
    public ResponseEntity<NotificationDetailResponse> cancelNotification(@PathVariable UUID id) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        NotificationDetailResponse response = notificationService.cancelNotification(id, applicationId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "List notifications", description = "List notifications for the current application")
    public ResponseEntity<List<NotificationResponse>> listNotifications() {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        List<NotificationResponse> notifications = notificationService.listNotifications(applicationId);
        return ResponseEntity.ok(notifications);
    }
}
