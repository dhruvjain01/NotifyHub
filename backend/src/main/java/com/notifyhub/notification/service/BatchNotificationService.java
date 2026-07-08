package com.notifyhub.notification.service;

import com.notifyhub.common.exception.RateLimitExceededException;
import com.notifyhub.common.exception.ResourceNotFoundException;
import com.notifyhub.common.exception.ValidationException;
import com.notifyhub.notification.dto.BatchRecipient;
import com.notifyhub.notification.dto.BatchRequest;
import com.notifyhub.notification.dto.BatchResponse;
import com.notifyhub.notification.dto.BatchStatusResponse;
import com.notifyhub.notification.entity.BatchOverallStatus;
import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.notification.entity.NotificationStatus;
import com.notifyhub.notification.idempotency.IdempotencyResult;
import com.notifyhub.notification.idempotency.IdempotencyService;
import com.notifyhub.notification.ratelimit.DatabaseRateLimiter;
import com.notifyhub.notification.ratelimit.RateLimitResult;
import com.notifyhub.notification.repository.NotificationRepository;
import com.notifyhub.notification.repository.StatusCountProjection;
import com.notifyhub.security.ApplicationContext;
import com.notifyhub.security.ApplicationContextHolder;
import com.notifyhub.template.entity.Template;
import com.notifyhub.template.service.TemplateService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class BatchNotificationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private static final Set<NotificationStatus> TERMINAL_STATUSES = EnumSet.of(
            NotificationStatus.DELIVERED,
            NotificationStatus.FAILED,
            NotificationStatus.CANCELLED
    );

    private final NotificationRepository notificationRepository;
    private final TemplateService templateService;
    private final DatabaseRateLimiter rateLimiter;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public BatchNotificationService(NotificationRepository notificationRepository,
                                    TemplateService templateService,
                                    DatabaseRateLimiter rateLimiter,
                                    IdempotencyService idempotencyService,
                                    ObjectMapper objectMapper) {
        this.notificationRepository = notificationRepository;
        this.templateService = templateService;
        this.rateLimiter = rateLimiter;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public BatchResponse submitBatch(UUID applicationId, BatchRequest request, String idempotencyKey) {
        // 0. Idempotency check
        boolean hasIdempotencyKey = idempotencyKey != null && !idempotencyKey.isBlank();
        if (hasIdempotencyKey) {
            String requestHash = computeBatchHash(request);
            IdempotencyResult result = idempotencyService.check(
                    applicationId, idempotencyKey, requestHash);

            if (result.isDuplicate()) {
                try {
                    return objectMapper.readValue(result.responseBody(), BatchResponse.class);
                } catch (JsonProcessingException e) {
                    throw new IllegalStateException("Failed to deserialize cached batch response", e);
                }
            }
        }

        // 1. Validate template exists
        Template template = templateService.resolveByName(applicationId, request.getTemplateName());

        // 2. Filter recipients by email format
        List<BatchRecipient> validRecipients = new ArrayList<>();
        int rejectedCount = 0;

        for (BatchRecipient recipient : request.getRecipients()) {
            if (recipient.getEmail() != null && EMAIL_PATTERN.matcher(recipient.getEmail()).matches()) {
                validRecipients.add(recipient);
            } else {
                rejectedCount++;
            }
        }

        // 3. Return HTTP 400 if zero valid recipients remain
        if (validRecipients.isEmpty()) {
            throw new ValidationException("No valid recipients after validation",
                    Map.of("recipients", "All recipients have invalid email formats"));
        }

        // 4. Check rate limit capacity
        ApplicationContext context = ApplicationContextHolder.get();
        RateLimitResult rateLimitResult = rateLimiter.checkBatchCapacity(context, validRecipients.size());

        if (!rateLimitResult.allowed()) {
            throw new RateLimitExceededException(
                    "Application rate limit exceeded for batch submission",
                    rateLimitResult.retryAfterSeconds()
            );
        }

        // 5. Generate shared batchId
        UUID batchId = UUID.randomUUID();

        // 6. Determine status and priority
        NotificationStatus status = request.getScheduledAt() != null
                ? NotificationStatus.QUEUED
                : NotificationStatus.CREATED;

        NotificationPriority priority = request.getPriority() != null
                ? request.getPriority()
                : NotificationPriority.NORMAL;

        // 7. Build N Notification entities
        Instant now = Instant.now();
        List<Notification> notifications = new ArrayList<>(validRecipients.size());

        for (BatchRecipient recipient : validRecipients) {
            Notification notification = Notification.builder()
                    .applicationId(applicationId)
                    .templateId(template.getId())
                    .templateVersion(template.getVersion())
                    .recipient(recipient.getEmail())
                    .variables(recipient.getVariables())
                    .status(status)
                    .priority(priority)
                    .scheduledAt(request.getScheduledAt())
                    .batchId(batchId)
                    .attemptCount(0)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            notifications.add(notification);
        }

        // 8. Bulk insert
        notificationRepository.saveAll(notifications);

        // 9. Increment rate limit counter atomically
        rateLimiter.incrementBy(context, validRecipients.size());

        // 10. Return BatchResponse
        int totalRecipients = request.getRecipients().size();
        BatchResponse response = BatchResponse.builder()
                .batchId(batchId)
                .totalRecipients(totalRecipients)
                .accepted(validRecipients.size())
                .rejected(rejectedCount)
                .status("PROCESSING")
                .createdAt(now)
                .build();

        // 11. Store idempotency record if key was provided
        if (hasIdempotencyKey) {
            try {
                String requestHash = computeBatchHash(request);
                String responseBody = objectMapper.writeValueAsString(response);
                idempotencyService.store(applicationId, idempotencyKey, batchId,
                        requestHash, responseBody, 202);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Failed to serialize batch response for idempotency storage", e);
            }
        }

        return response;
    }

    @Transactional(readOnly = true)
    public BatchStatusResponse getBatchStatus(UUID batchId, UUID applicationId) {
        // Verify batch belongs to the application
        boolean exists = notificationRepository.existsByBatchIdAndApplicationId(batchId, applicationId);
        if (!exists) {
            throw new ResourceNotFoundException(
                    "Batch not found with id: " + batchId);
        }

        // Query per-status counts
        List<StatusCountProjection> projections = notificationRepository.countByBatchIdGroupByStatus(batchId);

        // Build status counts map and compute total
        Map<NotificationStatus, Long> statusCountsByEnum = new EnumMap<>(NotificationStatus.class);
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        int totalCount = 0;

        for (StatusCountProjection projection : projections) {
            statusCountsByEnum.put(projection.getStatus(), projection.getCnt());
            statusCounts.put(projection.getStatus().name(), projection.getCnt());
            totalCount += projection.getCnt().intValue();
        }

        // Derive overall status
        BatchOverallStatus overallStatus = deriveOverallStatus(statusCountsByEnum);

        return BatchStatusResponse.builder()
                .batchId(batchId)
                .totalCount(totalCount)
                .statusCounts(statusCounts)
                .overallStatus(overallStatus.name())
                .build();
    }

    BatchOverallStatus deriveOverallStatus(Map<NotificationStatus, Long> statusCounts) {
        if (statusCounts.isEmpty()) {
            return BatchOverallStatus.PROCESSING;
        }

        for (Map.Entry<NotificationStatus, Long> entry : statusCounts.entrySet()) {
            if (entry.getValue() > 0 && !TERMINAL_STATUSES.contains(entry.getKey())) {
                return BatchOverallStatus.PROCESSING;
            }
        }

        return BatchOverallStatus.COMPLETED;
    }

    private String computeBatchHash(BatchRequest request) {
        try {
            // Build a deterministic string representation
            Map<String, Object> hashInput = new LinkedHashMap<>();
            hashInput.put("templateName", request.getTemplateName());
            hashInput.put("priority", request.getPriority() != null ? request.getPriority().name() : "NORMAL");
            hashInput.put("scheduledAt", request.getScheduledAt() != null ? request.getScheduledAt().toString() : null);
            hashInput.put("recipients", request.getRecipients());
            String json = objectMapper.writeValueAsString(hashInput);

            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(2 * hashBytes.length);
            for (byte b : hashBytes) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute batch request hash", e);
        }
    }
}

