package com.notifyhub.notification.ratelimit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rate_limit_counters",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_rate_limit_app_type_id_window",
                        columnNames = {"application_id", "counter_type", "identifier", "window_start"}
                )
        },
        indexes = {
                @Index(name = "idx_rate_limit_lookup",
                        columnList = "application_id, counter_type, identifier, window_start")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateLimitCounter {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "application_id", nullable = false)
    private UUID applicationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "counter_type", nullable = false, length = 20)
    private CounterType counterType;

    @Column(name = "identifier", nullable = false, length = 255)
    private String identifier;

    @Column(name = "window_start", nullable = false)
    private Instant windowStart;

    @Builder.Default
    @Column(name = "count", nullable = false)
    private Integer count = 0;
}
