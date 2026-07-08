package com.notifyhub.application.controller;

import com.notifyhub.application.dto.ApplicationResponse;
import com.notifyhub.application.dto.RegisterApplicationRequest;
import com.notifyhub.application.dto.RegisterApplicationResponse;
import com.notifyhub.application.dto.RotateKeyResponse;
import com.notifyhub.application.dto.UpdateConfigRequest;
import com.notifyhub.application.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/admin/applications")
@Tag(name = "Application Management", description = "Admin endpoints for managing tenant applications")
@SecurityRequirement(name = "BearerAuth")
public class ApplicationAdminController {

    private final ApplicationService applicationService;

    public ApplicationAdminController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @Operation(summary = "Register application", description = "Register a new backend application as a tenant")
    public ResponseEntity<RegisterApplicationResponse> registerApplication(
            @Valid @RequestBody RegisterApplicationRequest request) {
        RegisterApplicationResponse response = applicationService.register(
                request.getName(), request.getDescription(), request.getDefaultSender());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List applications", description = "List all registered applications")
    public ResponseEntity<List<ApplicationResponse>> listApplications() {
        List<ApplicationResponse> applications = applicationService.listApplications();
        return ResponseEntity.ok(applications);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get application details", description = "Get details of a specific application by ID")
    public ResponseEntity<ApplicationResponse> getApplication(@PathVariable UUID id) {
        ApplicationResponse response = applicationService.getApplication(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/rotate-key")
    @Operation(summary = "Rotate API key", description = "Rotate the API key for an application, invalidating the previous key")
    public ResponseEntity<RotateKeyResponse> rotateKey(@PathVariable UUID id) {
        RotateKeyResponse response = applicationService.rotateKey(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/enable")
    @Operation(summary = "Enable application", description = "Enable a previously disabled application")
    public ResponseEntity<ApplicationResponse> enableApplication(@PathVariable UUID id) {
        ApplicationResponse response = applicationService.enable(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/disable")
    @Operation(summary = "Disable application", description = "Disable an application, rejecting subsequent API requests")
    public ResponseEntity<ApplicationResponse> disableApplication(@PathVariable UUID id) {
        ApplicationResponse response = applicationService.disable(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/config")
    @Operation(summary = "Update application configuration", description = "Update provider, retry, and rate limit configuration for an application")
    public ResponseEntity<ApplicationResponse> updateConfig(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateConfigRequest request) {
        ApplicationResponse response = applicationService.updateConfig(id, request);
        return ResponseEntity.ok(response);
    }
}
