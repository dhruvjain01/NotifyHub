package com.notifyhub.dashboard;

import com.notifyhub.application.service.ApplicationService;
import com.notifyhub.dashboard.dto.MetricsResponse;
import com.notifyhub.dashboard.dto.OverviewMetricsResponse;
import com.notifyhub.notification.entity.NotificationStatus;
import com.notifyhub.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MetricsService {

    private final NotificationRepository notificationRepository;
    private final ApplicationService applicationService;

    public MetricsService(NotificationRepository notificationRepository,
                          ApplicationService applicationService) {
        this.notificationRepository = notificationRepository;
        this.applicationService = applicationService;
    }

    @Transactional(readOnly = true)
    public MetricsResponse getApplicationMetrics(UUID appId) {
        // This will throw ResourceNotFoundException if not owned by current user
        applicationService.getApplication(appId);

        long total = notificationRepository.countByApplicationId(appId);
        long delivered = notificationRepository.countByApplicationIdAndStatus(appId, NotificationStatus.DELIVERED);
        long failed = notificationRepository.countByApplicationIdAndStatus(appId, NotificationStatus.FAILED);
        long retrying = notificationRepository.countByApplicationIdAndStatus(appId, NotificationStatus.RETRYING);
        long queued = notificationRepository.countByApplicationIdAndStatus(appId, NotificationStatus.QUEUED);

        return MetricsResponse.builder()
                .applicationId(appId)
                .totalNotifications(total)
                .deliveredCount(delivered)
                .failedCount(failed)
                .retryingCount(retrying)
                .queuedCount(queued)
                .build();
    }

    @Transactional(readOnly = true)
    public OverviewMetricsResponse getOverviewMetrics() {
        List<UUID> ownedAppIds = applicationService.getOwnedApplicationIds();

        if (ownedAppIds.isEmpty()) {
            return OverviewMetricsResponse.builder()
                    .totalApplications(0L)
                    .totalNotifications(0L)
                    .deliveredCount(0L)
                    .failedCount(0L)
                    .build();
        }

        long totalNotifications = notificationRepository.countByApplicationIdIn(ownedAppIds);
        long delivered = notificationRepository.countByApplicationIdInAndStatus(ownedAppIds, NotificationStatus.DELIVERED);
        long failed = notificationRepository.countByApplicationIdInAndStatus(ownedAppIds, NotificationStatus.FAILED);

        return OverviewMetricsResponse.builder()
                .totalApplications((long) ownedAppIds.size())
                .totalNotifications(totalNotifications)
                .deliveredCount(delivered)
                .failedCount(failed)
                .build();
    }
}

