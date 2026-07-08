package com.notifyhub.notification.repository;

import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @Query(value = "SELECT * FROM notifications WHERE status = 'QUEUED' " +
            "AND scheduled_at <= NOW() " +
            "ORDER BY priority DESC, created_at ASC " +
            "LIMIT :limit " +
            "FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    List<Notification> findScheduledDue(@Param("limit") int limit);

    @Query(value = "SELECT * FROM notifications WHERE status = 'CREATED' " +
            "ORDER BY priority DESC, created_at ASC " +
            "LIMIT :limit " +
            "FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    List<Notification> findCreatedDue(@Param("limit") int limit);

    @Query(value = "SELECT * FROM notifications WHERE status = 'RETRYING' " +
            "AND next_retry_at <= NOW() " +
            "ORDER BY priority DESC, created_at ASC " +
            "LIMIT :limit " +
            "FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    List<Notification> findRetryDue(@Param("limit") int limit);

    Optional<Notification> findByIdAndApplicationId(UUID id, UUID applicationId);

    List<Notification> findByApplicationId(UUID applicationId);

    // Metrics queries - per application
    long countByApplicationId(UUID applicationId);

    long countByApplicationIdAndStatus(UUID applicationId, NotificationStatus status);

    // Metrics queries - platform-wide
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.status = :status")
    long countByStatus(@Param("status") NotificationStatus status);

    // Metrics queries - scoped to a set of application IDs (owner-scoped)
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.applicationId IN :appIds")
    long countByApplicationIdIn(@Param("appIds") List<UUID> appIds);

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.applicationId IN :appIds AND n.status = :status")
    long countByApplicationIdInAndStatus(@Param("appIds") List<UUID> appIds, @Param("status") NotificationStatus status);

    // Batch queries
    @Query("SELECT n.status AS status, COUNT(n) AS cnt FROM Notification n WHERE n.batchId = :batchId GROUP BY n.status")
    List<StatusCountProjection> countByBatchIdGroupByStatus(@Param("batchId") UUID batchId);

    boolean existsByBatchIdAndApplicationId(UUID batchId, UUID applicationId);
}
