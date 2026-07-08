package com.notifyhub.notification.repository;

import com.notifyhub.notification.entity.NotificationExecution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationExecutionRepository extends JpaRepository<NotificationExecution, UUID> {

    List<NotificationExecution> findByNotificationIdOrderByAttemptNumberDesc(UUID notificationId);

    List<NotificationExecution> findByExecutedAtAfter(Instant since);

    @Query("SELECT COUNT(e) FROM NotificationExecution e WHERE e.providerUsed = :provider AND e.executedAt > :since")
    long countByProviderSince(@Param("provider") String provider, @Param("since") Instant since);

    @Query("SELECT COUNT(e) FROM NotificationExecution e WHERE e.providerUsed = :provider AND e.outcome = 'SUCCESS' AND e.executedAt > :since")
    long countSuccessByProviderSince(@Param("provider") String provider, @Param("since") Instant since);
}
