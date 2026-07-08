package com.notifyhub.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notifyhub.common.exception.ResourceNotFoundException;
import com.notifyhub.common.exception.ValidationException;
import com.notifyhub.notification.dto.DryRunResponse;
import com.notifyhub.notification.dto.NotificationDetailResponse;
import com.notifyhub.notification.dto.NotificationExecutionResponse;
import com.notifyhub.notification.dto.NotificationResponse;
import com.notifyhub.notification.dto.SubmitNotificationRequest;
import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationExecution;
import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.notification.entity.NotificationStatus;
import com.notifyhub.notification.idempotency.IdempotencyResult;
import com.notifyhub.notification.idempotency.IdempotencyService;
import com.notifyhub.notification.repository.NotificationExecutionRepository;
import com.notifyhub.notification.repository.NotificationRepository;
import com.notifyhub.security.ApplicationContext;
import com.notifyhub.template.entity.Template;
import com.notifyhub.template.service.RenderResult;
import com.notifyhub.template.service.TemplateRenderer;
import com.notifyhub.template.service.TemplateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class NotificationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private final NotificationRepository notificationRepository;
    private final NotificationExecutionRepository executionRepository;
    private final TemplateService templateService;
    private final TemplateRenderer templateRenderer;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationExecutionRepository executionRepository,
                               TemplateService templateService,
                               TemplateRenderer templateRenderer,
                               IdempotencyService idempotencyService,
                               ObjectMapper objectMapper) {
        this.notificationRepository = notificationRepository;
        this.executionRepository = executionRepository;
        this.templateService = templateService;
        this.templateRenderer = templateRenderer;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public NotificationResponse submitNotification(UUID applicationId, SubmitNotificationRequest request) {
        // 0. Idempotency check — if key is provided, check for duplicates
        String idempotencyKey = request.getIdempotencyKey();
        boolean hasIdempotencyKey = idempotencyKey != null && !idempotencyKey.isBlank();

        if (hasIdempotencyKey) {
            IdempotencyResult result = idempotencyService.check(
                    applicationId, idempotencyKey, request.getRecipient(),
                    request.getTemplateName(), request.getVariables());

            if (result.isDuplicate()) {
                // Return the cached response
                try {
                    return objectMapper.readValue(result.responseBody(), NotificationResponse.class);
                } catch (JsonProcessingException e) {
                    throw new IllegalStateException("Failed to deserialize cached idempotency response", e);
                }
            }
            // Otherwise proceed with normal creation
        }

        // 1. Validate recipient email format
        validateRecipientEmail(request.getRecipient());

        // 2. Resolve template by name for the application
        Template template = templateService.resolveByName(applicationId, request.getTemplateName());

        // 3. Validate variables against template (render will throw InvalidTemplateVarsException if missing vars)
        templateRenderer.render(template.getSubject(), request.getVariables());
        templateRenderer.render(template.getBody(), request.getVariables());

        // 4. Validate scheduledAt if provided
        NotificationStatus status;
        if (request.getScheduledAt() != null) {
            if (!request.getScheduledAt().isAfter(Instant.now())) {
                throw new ValidationException("Scheduled time must be in the future",
                        Map.of("scheduledAt", "Must be a future timestamp"));
            }
            status = NotificationStatus.QUEUED;
        } else {
            status = NotificationStatus.CREATED;
        }

        // 5. Determine priority (default to NORMAL)
        NotificationPriority priority = request.getPriority() != null
                ? request.getPriority()
                : NotificationPriority.NORMAL;

        // 6. Build and persist notification
        Instant now = Instant.now();
        Notification notification = Notification.builder()
                .applicationId(applicationId)
                .templateId(template.getId())
                .templateVersion(template.getVersion())
                .recipient(request.getRecipient())
                .variables(request.getVariables())
                .status(status)
                .priority(priority)
                .scheduledAt(request.getScheduledAt())
                .idempotencyKey(request.getIdempotencyKey())
                .attemptCount(0)
                .createdAt(now)
                .updatedAt(now)
                .build();

        Notification saved = notificationRepository.save(notification);

        NotificationResponse response = NotificationResponse.builder()
                .id(saved.getId())
                .status(saved.getStatus())
                .priority(saved.getPriority())
                .scheduledAt(saved.getScheduledAt())
                .createdAt(saved.getCreatedAt())
                .build();

        // 7. Store idempotency record if key was provided
        if (hasIdempotencyKey) {
            try {
                String requestHash = idempotencyService.computeHash(
                        request.getRecipient(), request.getTemplateName(), request.getVariables());
                String responseBody = objectMapper.writeValueAsString(response);
                idempotencyService.store(applicationId, idempotencyKey, saved.getId(),
                        requestHash, responseBody, 201);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Failed to serialize notification response for idempotency storage", e);
            }
        }

        return response;
    }

    public DryRunResponse dryRun(UUID applicationId, SubmitNotificationRequest request, String senderAddress) {
        // 1. Same validation as submit
        validateRecipientEmail(request.getRecipient());

        // 2. Resolve template
        Template template = templateService.resolveByName(applicationId, request.getTemplateName());

        // 3. Render subject and body (will throw InvalidTemplateVarsException if missing vars)
        RenderResult renderedSubject = templateRenderer.render(template.getSubject(), request.getVariables());
        RenderResult renderedBody = templateRenderer.render(template.getBody(), request.getVariables());

        return DryRunResponse.builder()
                .renderedSubject(renderedSubject.renderedContent())
                .renderedBody(renderedBody.renderedContent())
                .senderAddress(senderAddress)
                .build();
    }

    @Transactional(readOnly = true)
    public NotificationDetailResponse getNotification(UUID notificationId, UUID applicationId) {
        Notification notification = notificationRepository.findByIdAndApplicationId(notificationId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification not found with id: " + notificationId));

        return toDetailResponse(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationExecutionResponse> getNotificationHistory(UUID notificationId, UUID applicationId) {
        // Verify notification belongs to the application
        notificationRepository.findByIdAndApplicationId(notificationId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification not found with id: " + notificationId));

        List<NotificationExecution> executions =
                executionRepository.findByNotificationIdOrderByAttemptNumberDesc(notificationId);

        return executions.stream()
                .map(this::toExecutionResponse)
                .toList();
    }

    @Transactional
    public NotificationDetailResponse cancelNotification(UUID notificationId, UUID applicationId) {
        Notification notification = notificationRepository.findByIdAndApplicationId(notificationId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification not found with id: " + notificationId));

        if (notification.getStatus() == NotificationStatus.QUEUED) {
            notification.setStatus(NotificationStatus.CANCELLED);
            notification.setUpdatedAt(Instant.now());
            notificationRepository.save(notification);
        } else {
            throw new ValidationException(
                    "Cannot cancel notification in status: " + notification.getStatus(),
                    Map.of("status", notification.getStatus().name()));
        }

        return toDetailResponse(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listNotifications(UUID applicationId) {
        return notificationRepository.findByApplicationId(applicationId).stream()
                .map(this::toResponse)
                .toList();
    }

    // --- Private helpers ---

    private void validateRecipientEmail(String email) {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("Invalid recipient email format",
                    Map.of("recipient", "Must be a valid email address"));
        }
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .status(notification.getStatus())
                .priority(notification.getPriority())
                .scheduledAt(notification.getScheduledAt())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    private NotificationDetailResponse toDetailResponse(Notification notification) {
        return NotificationDetailResponse.builder()
                .id(notification.getId())
                .applicationId(notification.getApplicationId())
                .templateId(notification.getTemplateId())
                .templateVersion(notification.getTemplateVersion())
                .recipient(notification.getRecipient())
                .variables(notification.getVariables())
                .status(notification.getStatus())
                .priority(notification.getPriority())
                .scheduledAt(notification.getScheduledAt())
                .idempotencyKey(notification.getIdempotencyKey())
                .attemptCount(notification.getAttemptCount())
                .nextRetryAt(notification.getNextRetryAt())
                .createdAt(notification.getCreatedAt())
                .updatedAt(notification.getUpdatedAt())
                .build();
    }

    private NotificationExecutionResponse toExecutionResponse(NotificationExecution execution) {
        return NotificationExecutionResponse.builder()
                .attemptNumber(execution.getAttemptNumber())
                .stepReached(execution.getStepReached())
                .outcome(execution.getOutcome())
                .failureReason(execution.getFailureReason())
                .providerUsed(execution.getProviderUsed())
                .executedAt(execution.getExecutedAt())
                .build();
    }
}

