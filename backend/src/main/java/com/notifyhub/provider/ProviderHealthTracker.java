package com.notifyhub.provider;

import com.notifyhub.config.NotifyHubProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.Iterator;

@Component
public class ProviderHealthTracker {

    private final ConcurrentHashMap<String, ConcurrentLinkedDeque<AttemptRecord>> providerAttempts;
    private final Duration windowDuration;
    private final double threshold;
    private final int minimumAttempts;

    private record AttemptRecord(boolean success, Instant timestamp) {}

    public ProviderHealthTracker(NotifyHubProperties properties) {
        this.providerAttempts = new ConcurrentHashMap<>();
        NotifyHubProperties.Provider.Health healthConfig = properties.getProvider().getHealth();
        this.windowDuration = Duration.ofSeconds(healthConfig.getWindowDurationSeconds());
        this.threshold = healthConfig.getThreshold();
        this.minimumAttempts = healthConfig.getMinimumAttempts();
    }

    public void recordSuccess(String providerName) {
        getOrCreateDeque(providerName).addLast(new AttemptRecord(true, Instant.now()));
    }

    public void recordFailure(String providerName) {
        getOrCreateDeque(providerName).addLast(new AttemptRecord(false, Instant.now()));
    }

    public boolean isHealthy(String providerName) {
        ConcurrentLinkedDeque<AttemptRecord> deque = providerAttempts.get(providerName);
        if (deque == null) {
            return true; // No data means healthy (no evidence of degradation)
        }

        evictExpired(deque);

        int total = 0;
        int successes = 0;
        Instant cutoff = Instant.now().minus(windowDuration);

        for (AttemptRecord record : deque) {
            if (record.timestamp().isAfter(cutoff)) {
                total++;
                if (record.success()) {
                    successes++;
                }
            }
        }

        if (total < minimumAttempts) {
            return true; // Not enough data to determine degradation
        }

        double successRate = (double) successes / total;
        return successRate >= threshold;
    }

    public double getSuccessRate(String providerName) {
        ConcurrentLinkedDeque<AttemptRecord> deque = providerAttempts.get(providerName);
        if (deque == null) {
            return 1.0; // No data assumes perfect health
        }

        evictExpired(deque);

        int total = 0;
        int successes = 0;
        Instant cutoff = Instant.now().minus(windowDuration);

        for (AttemptRecord record : deque) {
            if (record.timestamp().isAfter(cutoff)) {
                total++;
                if (record.success()) {
                    successes++;
                }
            }
        }

        if (total == 0) {
            return 1.0; // No attempts in window means healthy
        }

        return (double) successes / total;
    }

    public int[] getAttemptCounts(String providerName) {
        ConcurrentLinkedDeque<AttemptRecord> deque = providerAttempts.get(providerName);
        if (deque == null) {
            return new int[]{0, 0};
        }

        evictExpired(deque);

        int total = 0;
        int successes = 0;
        Instant cutoff = Instant.now().minus(windowDuration);

        for (AttemptRecord record : deque) {
            if (record.timestamp().isAfter(cutoff)) {
                total++;
                if (record.success()) {
                    successes++;
                }
            }
        }

        return new int[]{successes, total};
    }

    public String getStatus(String providerName) {
        return isHealthy(providerName) ? "HEALTHY" : "DEGRADED";
    }

    public Duration getWindowDuration() {
        return windowDuration;
    }

    private void evictExpired(ConcurrentLinkedDeque<AttemptRecord> deque) {
        Instant cutoff = Instant.now().minus(windowDuration);
        Iterator<AttemptRecord> iterator = deque.iterator();
        while (iterator.hasNext()) {
            AttemptRecord record = iterator.next();
            if (record.timestamp().isBefore(cutoff) || record.timestamp().equals(cutoff)) {
                iterator.remove();
            } else {
                // Since entries are added chronologically, once we find one within the window,
                // all subsequent entries are also within the window.
                break;
            }
        }
    }

    private ConcurrentLinkedDeque<AttemptRecord> getOrCreateDeque(String providerName) {
        return providerAttempts.computeIfAbsent(providerName, k -> new ConcurrentLinkedDeque<>());
    }
}

