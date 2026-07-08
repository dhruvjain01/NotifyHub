package com.notifyhub.application.service;

import com.notifyhub.application.dto.ApplicationResponse;
import com.notifyhub.application.dto.RegisterApplicationResponse;
import com.notifyhub.application.dto.RotateKeyResponse;
import com.notifyhub.application.dto.UpdateConfigRequest;
import com.notifyhub.application.entity.Application;
import com.notifyhub.application.entity.ApplicationApiKey;
import com.notifyhub.application.entity.ApplicationStatus;
import com.notifyhub.application.repository.ApplicationApiKeyRepository;
import com.notifyhub.application.repository.ApplicationRepository;
import com.notifyhub.audit.AuditContext;
import com.notifyhub.audit.AuditPublisher;
import com.notifyhub.audit.dto.AuditEvent;
import com.notifyhub.audit.entity.ActorType;
import com.notifyhub.audit.entity.OperationType;
import com.notifyhub.common.exception.DuplicateApplicationException;
import com.notifyhub.common.exception.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    private static final String API_KEY_PREFIX = "nhk_";

    private final ApplicationRepository applicationRepository;
    private final ApplicationApiKeyRepository applicationApiKeyRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditPublisher auditPublisher;

    public ApplicationService(ApplicationRepository applicationRepository,
                              ApplicationApiKeyRepository applicationApiKeyRepository,
                              PasswordEncoder passwordEncoder,
                              AuditPublisher auditPublisher) {
        this.applicationRepository = applicationRepository;
        this.applicationApiKeyRepository = applicationApiKeyRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditPublisher = auditPublisher;
    }

    @Transactional
    public RegisterApplicationResponse register(String name, String description, String defaultSender) {
        UUID currentUserId = AuditContext.currentAdminId();

        // Check for unique name within the same owner's applications
        applicationRepository.findByNameAndOwnerId(name, currentUserId).ifPresent(existing -> {
            throw new DuplicateApplicationException(
                    "Application with name '" + name + "' already exists");
        });

        // Generate API key
        String rawApiKey = generateApiKey();
        String keyHash = passwordEncoder.encode(rawApiKey);

        // Persist Application
        Instant now = Instant.now();
        Application application = Application.builder()
                .name(name)
                .description(description)
                .defaultSender(defaultSender)
                .ownerId(currentUserId)
                .status(ApplicationStatus.ACTIVE)
                .createdAt(now)
                .updatedAt(now)
                .build();

        Application savedApplication = applicationRepository.save(application);

        // Persist ApplicationApiKey
        ApplicationApiKey apiKey = ApplicationApiKey.builder()
                .applicationId(savedApplication.getId())
                .keyHash(keyHash)
                .active(true)
                .createdAt(now)
                .build();

        applicationApiKeyRepository.save(apiKey);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(currentUserId)
                .actorType(ActorType.ADMIN)
                .operationType(OperationType.APPLICATION_REGISTERED)
                .applicationId(savedApplication.getId())
                .resourceType("APPLICATION")
                .resourceId(savedApplication.getId())
                .build());

        return RegisterApplicationResponse.builder()
                .applicationId(savedApplication.getId())
                .apiKey(rawApiKey)
                .build();
    }

    @Transactional
    public RotateKeyResponse rotateKey(UUID applicationId) {
        Application application = findOwnedApplicationOrThrow(applicationId);

        // Generate new API key
        String rawApiKey = generateApiKey();
        String keyHash = passwordEncoder.encode(rawApiKey);

        Instant now = Instant.now();

        // Revoke all existing active keys for this application
        List<ApplicationApiKey> activeKeys = applicationApiKeyRepository
                .findByApplicationIdAndActiveTrue(applicationId);
        for (ApplicationApiKey key : activeKeys) {
            key.setActive(false);
            key.setRevokedAt(now);
        }
        applicationApiKeyRepository.saveAll(activeKeys);

        // Persist new API key
        ApplicationApiKey newApiKey = ApplicationApiKey.builder()
                .applicationId(applicationId)
                .keyHash(keyHash)
                .active(true)
                .createdAt(now)
                .build();

        applicationApiKeyRepository.save(newApiKey);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(AuditContext.currentAdminId())
                .actorType(ActorType.ADMIN)
                .operationType(OperationType.KEY_ROTATED)
                .applicationId(applicationId)
                .resourceType("APPLICATION")
                .resourceId(applicationId)
                .build());

        return RotateKeyResponse.builder()
                .applicationId(applicationId)
                .apiKey(rawApiKey)
                .build();
    }

    @Transactional
    public ApplicationResponse enable(UUID applicationId) {
        Application application = findOwnedApplicationOrThrow(applicationId);
        application.setStatus(ApplicationStatus.ACTIVE);
        application.setUpdatedAt(Instant.now());
        Application saved = applicationRepository.save(application);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(AuditContext.currentAdminId())
                .actorType(ActorType.ADMIN)
                .operationType(OperationType.APPLICATION_ENABLED)
                .applicationId(applicationId)
                .resourceType("APPLICATION")
                .resourceId(applicationId)
                .build());

        return toResponse(saved);
    }

    @Transactional
    public ApplicationResponse disable(UUID applicationId) {
        Application application = findOwnedApplicationOrThrow(applicationId);
        application.setStatus(ApplicationStatus.DISABLED);
        application.setUpdatedAt(Instant.now());
        Application saved = applicationRepository.save(application);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(AuditContext.currentAdminId())
                .actorType(ActorType.ADMIN)
                .operationType(OperationType.APPLICATION_DISABLED)
                .applicationId(applicationId)
                .resourceType("APPLICATION")
                .resourceId(applicationId)
                .build());

        return toResponse(saved);
    }

    @Transactional
    public ApplicationResponse updateConfig(UUID applicationId, UpdateConfigRequest configRequest) {
        Application application = findOwnedApplicationOrThrow(applicationId);

        if (configRequest.getPreferredProvider() != null) {
            application.setPreferredProvider(configRequest.getPreferredProvider());
        }
        if (configRequest.getRateLimitPerHour() != null) {
            application.setRateLimitPerHour(configRequest.getRateLimitPerHour());
        }
        if (configRequest.getRecipientRateLimitPerHour() != null) {
            application.setRecipientRateLimitPerHour(configRequest.getRecipientRateLimitPerHour());
        }
        if (configRequest.getMaxRetryAttempts() != null) {
            application.setMaxRetryAttempts(configRequest.getMaxRetryAttempts());
        }
        if (configRequest.getRetryBaseDelaySecs() != null) {
            application.setRetryBaseDelaySecs(configRequest.getRetryBaseDelaySecs());
        }
        if (configRequest.getRetryBackoffMultiplier() != null) {
            application.setRetryBackoffMultiplier(configRequest.getRetryBackoffMultiplier());
        }

        application.setUpdatedAt(Instant.now());
        Application saved = applicationRepository.save(application);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(AuditContext.currentAdminId())
                .actorType(ActorType.ADMIN)
                .operationType(OperationType.CONFIG_UPDATED)
                .applicationId(applicationId)
                .resourceType("APPLICATION")
                .resourceId(applicationId)
                .changeSummary(Map.of(
                        "preferredProvider", String.valueOf(application.getPreferredProvider()),
                        "rateLimitPerHour", String.valueOf(application.getRateLimitPerHour()),
                        "maxRetryAttempts", String.valueOf(application.getMaxRetryAttempts())
                ))
                .build());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listApplications() {
        UUID currentUserId = AuditContext.currentAdminId();
        return applicationRepository.findByOwnerIdAndStatusNot(currentUserId, ApplicationStatus.DELETED)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getApplication(UUID applicationId) {
        Application application = findOwnedApplicationOrThrow(applicationId);
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public List<UUID> getOwnedApplicationIds() {
        UUID currentUserId = AuditContext.currentAdminId();
        return applicationRepository.findByOwnerIdAndStatusNot(currentUserId, ApplicationStatus.DELETED)
                .stream()
                .map(Application::getId)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public boolean isOwnedByCurrentUser(UUID applicationId) {
        UUID currentUserId = AuditContext.currentAdminId();
        return applicationRepository.findByIdAndOwnerId(applicationId, currentUserId).isPresent();
    }

    private Application findOwnedApplicationOrThrow(UUID applicationId) {
        UUID currentUserId = AuditContext.currentAdminId();
        return applicationRepository.findByIdAndOwnerId(applicationId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application with id '" + applicationId + "' not found"));
    }

    private String generateApiKey() {
        return API_KEY_PREFIX + UUID.randomUUID().toString().replace("-", "");
    }

    private ApplicationResponse toResponse(Application application) {
        return ApplicationResponse.builder()
                .id(application.getId())
                .name(application.getName())
                .description(application.getDescription())
                .status(application.getStatus())
                .defaultSender(application.getDefaultSender())
                .preferredProvider(application.getPreferredProvider())
                .rateLimitPerHour(application.getRateLimitPerHour())
                .recipientRateLimitPerHour(application.getRecipientRateLimitPerHour())
                .maxRetryAttempts(application.getMaxRetryAttempts())
                .retryBaseDelaySecs(application.getRetryBaseDelaySecs())
                .retryBackoffMultiplier(application.getRetryBackoffMultiplier())
                .createdAt(application.getCreatedAt())
                .updatedAt(application.getUpdatedAt())
                .build();
    }
}

