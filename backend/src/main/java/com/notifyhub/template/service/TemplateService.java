package com.notifyhub.template.service;

import com.notifyhub.audit.AuditContext;
import com.notifyhub.audit.AuditPublisher;
import com.notifyhub.audit.dto.AuditEvent;
import com.notifyhub.audit.entity.ActorType;
import com.notifyhub.audit.entity.OperationType;
import com.notifyhub.common.exception.ResourceNotFoundException;
import com.notifyhub.common.exception.TemplateNotFoundException;
import com.notifyhub.common.exception.ValidationException;
import com.notifyhub.template.entity.Template;
import com.notifyhub.template.repository.TemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final AuditPublisher auditPublisher;

    public TemplateService(TemplateRepository templateRepository, AuditPublisher auditPublisher) {
        this.templateRepository = templateRepository;
        this.auditPublisher = auditPublisher;
    }

    private ActorType resolveActorType() {
        UUID actorId = AuditContext.currentAdminId();
        // AuditContext returns a zero UUID when no admin is authenticated
        if (actorId.equals(UUID.fromString("00000000-0000-0000-0000-000000000000"))) {
            return ActorType.SYSTEM;
        }
        return ActorType.ADMIN;
    }

    @Transactional
    public Template createTemplate(UUID applicationId, String name, String subject, String body) {
        Optional<Template> existing = templateRepository.findByApplicationIdAndNameAndActiveTrue(applicationId, name);
        if (existing.isPresent()) {
            throw new ValidationException("Template name already in use");
        }

        Instant now = Instant.now();
        Template template = Template.builder()
                .applicationId(applicationId)
                .name(name)
                .subject(subject)
                .body(body)
                .version(1)
                .active(true)
                .deleted(false)
                .createdAt(now)
                .updatedAt(now)
                .build();

        Template saved = templateRepository.save(template);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(AuditContext.currentAdminId())
                .actorType(resolveActorType())
                .operationType(OperationType.TEMPLATE_CREATED)
                .applicationId(applicationId)
                .resourceType("TEMPLATE")
                .resourceId(saved.getId())
                .build());

        return saved;
    }

    @Transactional
    public Template updateTemplate(UUID templateId, UUID applicationId, String subject, String body) {
        Template current = templateRepository.findByIdAndApplicationId(templateId, applicationId)
                .filter(t -> t.getActive() && !t.getDeleted())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Template not found with id: " + templateId));

        // Mark current version as inactive
        current.setActive(false);
        current.setUpdatedAt(Instant.now());
        templateRepository.save(current);

        // Create new version
        Instant now = Instant.now();
        Template newVersion = Template.builder()
                .applicationId(applicationId)
                .name(current.getName())
                .subject(subject)
                .body(body)
                .version(current.getVersion() + 1)
                .active(true)
                .deleted(false)
                .createdAt(now)
                .updatedAt(now)
                .build();

        Template savedNewVersion = templateRepository.save(newVersion);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(AuditContext.currentAdminId())
                .actorType(resolveActorType())
                .operationType(OperationType.TEMPLATE_UPDATED)
                .applicationId(applicationId)
                .resourceType("TEMPLATE")
                .resourceId(savedNewVersion.getId())
                .build());

        return savedNewVersion;
    }

    @Transactional
    public void deleteTemplate(UUID templateId, UUID applicationId) {
        Template template = templateRepository.findByIdAndApplicationId(templateId, applicationId)
                .filter(t -> !t.getDeleted())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Template not found with id: " + templateId));

        // Soft-delete all versions with the same name for this application
        List<Template> allVersions = templateRepository.findByApplicationIdAndNameAndDeletedFalse(
                applicationId, template.getName());
        Instant now = Instant.now();
        for (Template version : allVersions) {
            version.setDeleted(true);
            version.setUpdatedAt(now);
        }
        templateRepository.saveAll(allVersions);

        auditPublisher.publish(AuditEvent.builder()
                .actorId(AuditContext.currentAdminId())
                .actorType(resolveActorType())
                .operationType(OperationType.TEMPLATE_DELETED)
                .applicationId(applicationId)
                .resourceType("TEMPLATE")
                .resourceId(templateId)
                .build());
    }

    @Transactional(readOnly = true)
    public List<Template> listTemplates(UUID applicationId) {
        return templateRepository.findByApplicationIdAndDeletedFalse(applicationId);
    }

    @Transactional(readOnly = true)
    public Template resolveByName(UUID applicationId, String name) {
        return templateRepository.findByApplicationIdAndNameAndActiveTrue(applicationId, name)
                .filter(t -> !t.getDeleted())
                .orElseThrow(() -> new TemplateNotFoundException(
                        "Template not found: " + name));
    }

    @Transactional(readOnly = true)
    public Template resolveByVersion(UUID templateId, int version) {
        // First find the template to get its applicationId and name
        Template reference = templateRepository.findById(templateId)
                .orElseThrow(() -> new TemplateNotFoundException(
                        "Template not found with id: " + templateId));

        return templateRepository.findByApplicationIdAndNameAndVersion(
                        reference.getApplicationId(), reference.getName(), version)
                .orElseThrow(() -> new TemplateNotFoundException(
                        "Template version " + version + " not found for template: " + reference.getName()));
    }

    @Transactional(readOnly = true)
    public Template getTemplate(UUID templateId, UUID applicationId) {
        return templateRepository.findByIdAndApplicationId(templateId, applicationId)
                .filter(t -> !t.getDeleted())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Template not found with id: " + templateId));
    }

    @Transactional(readOnly = true)
    public Template getTemplate(UUID templateId) {
        return templateRepository.findById(templateId)
                .filter(t -> !t.getDeleted())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Template not found with id: " + templateId));
    }

    @Transactional(readOnly = true)
    public List<Template> listVersionsByTemplateId(UUID templateId, UUID applicationId) {
        Template template = templateRepository.findByIdAndApplicationId(templateId, applicationId)
                .filter(t -> !t.getDeleted())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Template not found with id: " + templateId));

        return templateRepository.findByApplicationIdAndNameAndDeletedFalseOrderByVersionDesc(
                applicationId, template.getName());
    }
}

