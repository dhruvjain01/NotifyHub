package com.notifyhub.notification.engine;

import com.notifyhub.common.exception.InvalidTemplateVarsException;
import com.notifyhub.common.exception.TemplateNotFoundException;
import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationExecution;
import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.notification.entity.NotificationStatus;
import com.notifyhub.notification.repository.NotificationExecutionRepository;
import com.notifyhub.notification.repository.NotificationRepository;
import com.notifyhub.provider.EmailMessage;
import com.notifyhub.provider.EmailProvider;
import com.notifyhub.provider.ProviderHealthTracker;
import com.notifyhub.provider.ProviderSelector;
import com.notifyhub.provider.exception.ProviderException;
import com.notifyhub.security.ApplicationContext;
import com.notifyhub.template.entity.Template;
import com.notifyhub.template.service.RenderResult;
import com.notifyhub.template.service.TemplateRenderer;
import com.notifyhub.template.service.TemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationEngine implements NotificationProcessor {

    private static final Logger log = LoggerFactory.getLogger(NotificationEngine.class);

    private static final long MAX_RETRY_DELAY_SECONDS = 3600L;

    private final TemplateService templateService;
    private final TemplateRenderer templateRenderer;
    private final ProviderSelector providerSelector;
    private final ProviderHealthTracker providerHealthTracker;
    private final NotificationRepository notificationRepository;
    private final NotificationExecutionRepository notificationExecutionRepository;

    public NotificationEngine(
            TemplateService templateService,
            TemplateRenderer templateRenderer,
            ProviderSelector providerSelector,
            ProviderHealthTracker providerHealthTracker,
            NotificationRepository notificationRepository,
            NotificationExecutionRepository notificationExecutionRepository) {
        this.templateService = templateService;
        this.templateRenderer = templateRenderer;
        this.providerSelector = providerSelector;
        this.providerHealthTracker = providerHealthTracker;
        this.notificationRepository = notificationRepository;
        this.notificationExecutionRepository = notificationExecutionRepository;
    }

    @Override
    @Transactional
    public void process(Notification notification, ApplicationContext context) {
        String providerName = null;

        try {
            // Step 1: Validate — update status to VALIDATED
            updateStatus(notification, NotificationStatus.VALIDATED);

            // Step 2: Render template
            Template template = templateService.resolveByVersion(
                    notification.getTemplateId(), notification.getTemplateVersion());

            RenderResult renderedSubject = templateRenderer.render(
                    template.getSubject(), notification.getVariables());
            RenderResult renderedBody = templateRenderer.render(
                    template.getBody(), notification.getVariables());

            // Step 3: Resolve provider
            EmailProvider provider = providerSelector.select(context);
            providerName = provider.name();

            // Step 4: Update status to PROCESSING
            updateStatus(notification, NotificationStatus.PROCESSING);

            // Step 5: Send email
            EmailMessage message = EmailMessage.of(
                    context.senderAddress(),
                    notification.getRecipient(),
                    renderedSubject.renderedContent(),
                    renderedBody.renderedContent());
            provider.send(message);

            // Step 6: Success path
            updateStatus(notification, NotificationStatus.DELIVERED);
            recordExecution(notification, notification.getAttemptCount() + 1,
                    "SEND", "SUCCESS", null, providerName);
            providerHealthTracker.recordSuccess(providerName);

            log.info("Notification {} delivered successfully via provider {}",
                    notification.getId(), providerName);

        } catch (TemplateNotFoundException e) {
            // Pre-send failure: template resolution failed
            log.warn("Notification {} failed at RENDER step: {}", notification.getId(), e.getMessage());
            updateStatus(notification, NotificationStatus.FAILED);
            recordExecution(notification, notification.getAttemptCount() + 1,
                    "RENDER", "FAILURE", e.getMessage(), null);

        } catch (InvalidTemplateVarsException e) {
            // Pre-send failure: template variable validation failed
            log.warn("Notification {} failed at VALIDATE step: {}", notification.getId(), e.getMessage());
            updateStatus(notification, NotificationStatus.FAILED);
            recordExecution(notification, notification.getAttemptCount() + 1,
                    "VALIDATE", "FAILURE", e.getMessage(), null);

        } catch (ProviderException e) {
            // Provider send failure
            log.warn("Notification {} failed during send via provider {}: {}",
                    notification.getId(), providerName, e.getMessage());

            recordExecution(notification, notification.getAttemptCount() + 1,
                    "SEND", "FAILURE", e.getMessage(), providerName);

            if (providerName != null) {
                providerHealthTracker.recordFailure(providerName);
            }

            if (e.isRetryable()) {
                handleRetryableFailure(notification, context, e);
            } else {
                updateStatus(notification, NotificationStatus.FAILED);
            }

        } catch (Exception e) {
            // Unexpected failure — treat as non-retryable
            log.error("Notification {} failed with unexpected error: {}",
                    notification.getId(), e.getMessage(), e);
            updateStatus(notification, NotificationStatus.FAILED);
            recordExecution(notification, notification.getAttemptCount() + 1,
                    "UNKNOWN", "FAILURE", e.getMessage(), providerName);
        }
    }

    private void updateStatus(Notification notification, NotificationStatus newStatus) {
        notification.setStatus(newStatus);
        notification.setUpdatedAt(Instant.now());
        notificationRepository.save(notification);
    }

    private void recordExecution(Notification notification, int attemptNumber,
                                 String stepReached, String outcome,
                                 String failureReason, String providerName) {
        NotificationExecution execution = NotificationExecution.builder()
                .notificationId(notification.getId())
                .attemptNumber(attemptNumber)
                .stepReached(stepReached)
                .outcome(outcome)
                .failureReason(failureReason)
                .providerUsed(providerName)
                .executedAt(Instant.now())
                .build();
        notificationExecutionRepository.save(execution);
    }

    private void handleRetryableFailure(Notification notification, ApplicationContext context,
                                        ProviderException exception) {
        int currentAttempt = notification.getAttemptCount() + 1;
        notification.setAttemptCount(currentAttempt);

        int maxRetryAttempts = context.maxRetryAttempts();

        if (currentAttempt < maxRetryAttempts) {
            // Schedule retry with exponential backoff
            long baseDelay = context.retryBaseDelaySecs();
            double multiplier = context.retryBackoffMultiplier();
            double priorityFactor = getPriorityFactor(notification.getPriority());

            long rawDelay = (long) (baseDelay * Math.pow(multiplier, currentAttempt - 1));
            long cappedDelay = Math.min(rawDelay, MAX_RETRY_DELAY_SECONDS);
            long adjustedDelay = (long) (cappedDelay * priorityFactor);

            Instant nextRetryAt = Instant.now().plusSeconds(adjustedDelay);
            notification.setNextRetryAt(nextRetryAt);

            updateStatus(notification, NotificationStatus.RETRYING);

            log.info("Notification {} scheduled for retry. Attempt {}/{}, next retry at {}",
                    notification.getId(), currentAttempt, maxRetryAttempts, nextRetryAt);
        } else {
            // Maximum attempts exhausted
            updateStatus(notification, NotificationStatus.FAILED);
            log.warn("Notification {} permanently failed after {} attempts",
                    notification.getId(), currentAttempt);
        }
    }

    private double getPriorityFactor(NotificationPriority priority) {
        return switch (priority) {
            case HIGH -> 0.5;
            case NORMAL -> 1.0;
            case LOW -> 2.0;
        };
    }
}

