package com.notifyhub.notification.ratelimit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RateLimitCounterRepository extends JpaRepository<RateLimitCounter, UUID> {

    @Query(value = "INSERT INTO rate_limit_counters (id, application_id, counter_type, identifier, window_start, count) " +
            "VALUES (:id, :applicationId, :counterType, :identifier, :windowStart, 1) " +
            "ON CONFLICT (application_id, counter_type, identifier, window_start) " +
            "DO UPDATE SET count = rate_limit_counters.count + 1 " +
            "RETURNING count",
            nativeQuery = true)
    int incrementAndGetCount(@Param("id") UUID id,
                             @Param("applicationId") UUID applicationId,
                             @Param("counterType") String counterType,
                             @Param("identifier") String identifier,
                             @Param("windowStart") Instant windowStart);

    @Query(value = "INSERT INTO rate_limit_counters (id, application_id, counter_type, identifier, window_start, count) " +
            "VALUES (:id, :applicationId, :counterType, :identifier, :windowStart, :amount) " +
            "ON CONFLICT (application_id, counter_type, identifier, window_start) " +
            "DO UPDATE SET count = rate_limit_counters.count + :amount " +
            "RETURNING count",
            nativeQuery = true)
    int incrementAndGetCountBy(@Param("id") UUID id,
                               @Param("applicationId") UUID applicationId,
                               @Param("counterType") String counterType,
                               @Param("identifier") String identifier,
                               @Param("windowStart") Instant windowStart,
                               @Param("amount") int amount);

    Optional<RateLimitCounter> findByApplicationIdAndCounterTypeAndIdentifierAndWindowStart(
            UUID applicationId,
            CounterType counterType,
            String identifier,
            Instant windowStart);
}
