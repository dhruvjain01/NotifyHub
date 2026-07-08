package com.notifyhub.provider;

import org.springframework.boot.actuate.health.AbstractHealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProviderHealthIndicator extends AbstractHealthIndicator {

    private final List<EmailProvider> providers;
    private final ProviderHealthTracker healthTracker;

    public ProviderHealthIndicator(List<EmailProvider> providers,
                                   ProviderHealthTracker healthTracker) {
        super("Provider health check failed");
        this.providers = providers;
        this.healthTracker = healthTracker;
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        builder.up();

        for (EmailProvider provider : providers) {
            String providerName = provider.name();
            String status = healthTracker.getStatus(providerName);
            double successRate = healthTracker.getSuccessRate(providerName);

            builder.withDetail(providerName, new ProviderHealthDetail(
                    status,
                    Math.round(successRate * 10000.0) / 100.0 // percentage with 2 decimal places
            ));
        }
    }

    public record ProviderHealthDetail(String status, double successRatePercent) {}
}

