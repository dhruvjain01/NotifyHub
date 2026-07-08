package com.notifyhub.template.controller;

import com.notifyhub.application.service.ApplicationService;
import com.notifyhub.template.dto.AdminCreateTemplateRequest;
import com.notifyhub.template.dto.PreviewRequest;
import com.notifyhub.template.dto.PreviewResponse;
import com.notifyhub.template.dto.TemplateResponse;
import com.notifyhub.template.dto.UpdateTemplateRequest;
import com.notifyhub.template.entity.Template;
import com.notifyhub.template.service.RenderResult;
import com.notifyhub.template.service.TemplateRenderer;
import com.notifyhub.template.service.TemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/templates")
@Tag(name = "Template Management (Admin)")
@SecurityRequirement(name = "BearerAuth")
public class TemplateAdminController {

    private final TemplateService templateService;
    private final TemplateRenderer templateRenderer;
    private final ApplicationService applicationService;

    public TemplateAdminController(TemplateService templateService,
                                   TemplateRenderer templateRenderer,
                                   ApplicationService applicationService) {
        this.templateService = templateService;
        this.templateRenderer = templateRenderer;
        this.applicationService = applicationService;
    }

    @GetMapping
    @Operation(summary = "List templates", description = "List all templates for an application owned by the current user, ordered by most recently updated")
    public ResponseEntity<List<TemplateResponse>> listTemplates(@RequestParam UUID applicationId) {
        // Verify ownership — throws ResourceNotFoundException if not owned
        applicationService.getApplication(applicationId);

        List<Template> templates = templateService.listTemplates(applicationId);
        List<TemplateResponse> responses = templates.stream()
                .sorted(Comparator.comparing(Template::getUpdatedAt).reversed())
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get template", description = "Get a specific template by ID")
    public ResponseEntity<TemplateResponse> getTemplate(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID applicationId) {
        Template template = resolveTemplate(id, applicationId);
        return ResponseEntity.ok(toResponse(template));
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "Get template versions", description = "Get all versions of a template ordered by version descending")
    public ResponseEntity<List<TemplateResponse>> getTemplateVersions(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID applicationId) {
        Template template = resolveTemplate(id, applicationId);
        List<Template> versions = templateService.listVersionsByTemplateId(id, template.getApplicationId());
        List<TemplateResponse> responses = versions.stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PostMapping
    @Operation(summary = "Create template", description = "Create a new template for an application owned by the current user")
    public ResponseEntity<TemplateResponse> createTemplate(
            @Valid @RequestBody AdminCreateTemplateRequest request) {
        // Verify ownership — throws ResourceNotFoundException if not owned
        applicationService.getApplication(request.getApplicationId());

        Template template = templateService.createTemplate(
                request.getApplicationId(),
                request.getName(),
                request.getSubject(),
                request.getBody());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(template));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update template", description = "Update a template, creating a new version")
    public ResponseEntity<TemplateResponse> updateTemplate(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID applicationId,
            @Valid @RequestBody UpdateTemplateRequest request) {
        Template template = resolveTemplate(id, applicationId);
        Template updated = templateService.updateTemplate(
                id, template.getApplicationId(), request.getSubject(), request.getBody());
        return ResponseEntity.ok(toResponse(updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete template", description = "Soft-delete a template and all its versions")
    public ResponseEntity<Void> deleteTemplate(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID applicationId) {
        Template template = resolveTemplate(id, applicationId);
        templateService.deleteTemplate(id, template.getApplicationId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/preview")
    @Operation(summary = "Preview template", description = "Preview a template with variable substitution")
    public ResponseEntity<PreviewResponse> previewTemplate(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID applicationId,
            @Valid @RequestBody PreviewRequest request) {
        Template template = resolveTemplate(id, applicationId);

        RenderResult renderedSubject = templateRenderer.render(
                template.getSubject(), request.getVariables());
        RenderResult renderedBody = templateRenderer.render(
                template.getBody(), request.getVariables());

        PreviewResponse response = PreviewResponse.builder()
                .renderedSubject(renderedSubject.renderedContent())
                .renderedBody(renderedBody.renderedContent())
                .build();
        return ResponseEntity.ok(response);
    }

    private Template resolveTemplate(UUID id, UUID applicationId) {
        if (applicationId != null) {
            // Verify ownership — throws ResourceNotFoundException if not owned
            applicationService.getApplication(applicationId);
            return templateService.getTemplate(id, applicationId);
        }
        // Without applicationId, get the template and verify ownership via its applicationId
        Template template = templateService.getTemplate(id);
        applicationService.getApplication(template.getApplicationId());
        return template;
    }

    private TemplateResponse toResponse(Template template) {
        return TemplateResponse.builder()
                .id(template.getId())
                .name(template.getName())
                .subject(template.getSubject())
                .body(template.getBody())
                .version(template.getVersion())
                .active(template.getActive())
                .createdAt(template.getCreatedAt())
                .updatedAt(template.getUpdatedAt())
                .build();
    }
}
