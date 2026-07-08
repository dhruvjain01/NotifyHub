package com.notifyhub.audit.repository;

import com.notifyhub.audit.entity.AuditLog;
import com.notifyhub.audit.entity.OperationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByApplicationId(UUID applicationId, Pageable pageable);

    Page<AuditLog> findByOperationType(OperationType operationType, Pageable pageable);

    Page<AuditLog> findByCreatedAtBetween(Instant from, Instant to, Pageable pageable);

    Page<AuditLog> findByApplicationIdAndCreatedAtBetween(UUID applicationId, Instant from, Instant to, Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.applicationId IN :appIds OR a.actorId = :actorId")
    Page<AuditLog> findByApplicationIdInOrActorId(
            @Param("appIds") List<UUID> appIds,
            @Param("actorId") UUID actorId,
            Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.operationType = :opType AND (a.applicationId IN :appIds OR a.actorId = :actorId)")
    Page<AuditLog> findByOperationTypeAndApplicationIdInOrActorId(
            @Param("opType") OperationType operationType,
            @Param("appIds") List<UUID> appIds,
            @Param("actorId") UUID actorId,
            Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.createdAt BETWEEN :from AND :to AND (a.applicationId IN :appIds OR a.actorId = :actorId)")
    Page<AuditLog> findByCreatedAtBetweenAndApplicationIdInOrActorId(
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("appIds") List<UUID> appIds,
            @Param("actorId") UUID actorId,
            Pageable pageable);
}

