package com.notifyhub.dashboard;

import com.notifyhub.application.dto.ApplicationResponse;
import com.notifyhub.application.service.ApplicationService;
import com.notifyhub.dashboard.dto.DashboardResponse;
import com.notifyhub.dashboard.dto.MetricsResponse;
import com.notifyhub.dashboard.dto.OverviewMetricsResponse;
import com.notifyhub.dashboard.dto.ProviderHealthResponse;
import com.notifyhub.notification.repository.NotificationExecutionRepository;
import com.notifyhub.provider.ProviderHealthTracker;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Dashboard & Metrics", description = "Admin APIs for viewing notification metrics and platform dashboard")
@SecurityRequirement(name = "BearerAuth")
public class MetricsController {

    private final MetricsService metricsService;
    private final ApplicationService applicationService;
    private final ProviderHealthTracker providerHealthTracker;
    private final NotificationExecutionRepository executionRepository;

    public MetricsController(MetricsService metricsService,
                             ApplicationService applicationService,
                             ProviderHealthTracker providerHealthTracker,
                             NotificationExecutionRepository executionRepository) {
        this.metricsService = metricsService;
        this.applicationService = applicationService;
        this.providerHealthTracker = providerHealthTracker;
        this.executionRepository = executionRepository;
    }

    @GetMapping("/metrics/{appId}")
    @Operation(summary = "Get per-application metrics",
            description = "Returns notification counts by status for a specific application owned by the current user")
    public ResponseEntity<MetricsResponse> getApplicationMetrics(@PathVariable UUID appId) {
        MetricsResponse metrics = metricsService.getApplicationMetrics(appId);
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/metrics/overview")
    @Operation(summary = "Get user-scoped overview metrics",
            description = "Returns aggregate notification metrics across the current user's applications")
    public ResponseEntity<OverviewMetricsResponse> getOverviewMetrics() {
        OverviewMetricsResponse overview = metricsService.getOverviewMetrics();
        return ResponseEntity.ok(overview);
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get admin dashboard",
            description = "Returns combined dashboard data: user's application list, scoped overview metrics, and provider health")
    public ResponseEntity<DashboardResponse> getDashboard() {
        List<ApplicationResponse> applications = applicationService.listApplications();
        OverviewMetricsResponse overview = metricsService.getOverviewMetrics();
        List<ProviderHealthResponse> providerHealth = getProviderHealth();

        DashboardResponse dashboard = DashboardResponse.builder()
                .applications(applications)
                .overview(overview)
                .providerHealth(providerHealth)
                .build();

        return ResponseEntity.ok(dashboard);
    }

    private List<ProviderHealthResponse> getProviderHealth() {
        Instant since = Instant.now().minusSeconds(86400); // Last 24 hours

        long smtpTotal = executionRepository.countByProviderSince("smtp", since);
        long smtpSuccess = executionRepository.countSuccessByProviderSince("smtp", since);
        long brevoTotal = executionRepository.countByProviderSince("brevo", since);
        long brevoSuccess = executionRepository.countSuccessByProviderSince("brevo", since);

        return List.of(
                ProviderHealthResponse.builder()
                        .providerName("smtp")
                        .status(deriveStatus(smtpSuccess, smtpTotal))
                        .successRate(smtpTotal > 0 ? (double) smtpSuccess / smtpTotal : 1.0)
                        .successCount((int) smtpSuccess)
                        .totalCount((int) smtpTotal)
                        .build(),
                ProviderHealthResponse.builder()
                        .providerName("brevo")
                        .status(deriveStatus(brevoSuccess, brevoTotal))
                        .successRate(brevoTotal > 0 ? (double) brevoSuccess / brevoTotal : 1.0)
                        .successCount((int) brevoSuccess)
                        .totalCount((int) brevoTotal)
                        .build()
        );
    }

    private String deriveStatus(long success, long total) {
        if (total == 0) return "HEALTHY"; // No data, assume healthy
        double rate = (double) success / total;
        return rate >= 0.8 ? "HEALTHY" : "DEGRADED";
    }
}

