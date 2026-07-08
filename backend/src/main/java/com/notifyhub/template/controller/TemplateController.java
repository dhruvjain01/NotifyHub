package com.notifyhub.template.controller;

import com.notifyhub.security.ApplicationContextHolder;
import com.notifyhub.template.dto.CreateTemplateRequest;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/templates")
@Tag(name = "Templates", description = "Platform API endpoints for template management")
@SecurityRequirement(name = "ApiKey")
public class TemplateController {

    private final TemplateService templateService;
    private final TemplateRenderer templateRenderer;

    public TemplateController(TemplateService templateService, TemplateRenderer templateRenderer) {
        this.templateService = templateService;
        this.templateRenderer = templateRenderer;
    }

    @PostMapping
    @Operation(summary = "Create template", description = "Create a new template for the current application")
    public ResponseEntity<TemplateResponse> createTemplate(
            @Valid @RequestBody CreateTemplateRequest request) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        Template template = templateService.createTemplate(
                applicationId, request.getName(), request.getSubject(), request.getBody());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(template));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update template", description = "Update a template, creating a new version")
    public ResponseEntity<TemplateResponse> updateTemplate(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTemplateRequest request) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        Template template = templateService.updateTemplate(
                id, applicationId, request.getSubject(), request.getBody());
        return ResponseEntity.ok(toResponse(template));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete template", description = "Soft-delete a template and all its versions")
    public ResponseEntity<Void> deleteTemplate(@PathVariable UUID id) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        templateService.deleteTemplate(id, applicationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "List templates", description = "List all templates for the current application")
    public ResponseEntity<List<TemplateResponse>> listTemplates() {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        List<Template> templates = templateService.listTemplates(applicationId);
        List<TemplateResponse> responses = templates.stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get template details", description = "Get details of a specific template")
    public ResponseEntity<TemplateResponse> getTemplate(@PathVariable UUID id) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        Template template = templateService.getTemplate(id, applicationId);
        return ResponseEntity.ok(toResponse(template));
    }

    @PostMapping("/{id}/preview")
    @Operation(summary = "Preview template", description = "Preview a template with variable substitution")
    public ResponseEntity<PreviewResponse> previewTemplate(
            @PathVariable UUID id,
            @Valid @RequestBody PreviewRequest request) {
        UUID applicationId = ApplicationContextHolder.get().applicationId();
        Template template = templateService.getTemplate(id, applicationId);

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
