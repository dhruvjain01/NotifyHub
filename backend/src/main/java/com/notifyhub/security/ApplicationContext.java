package com.notifyhub.security;

import com.notifyhub.application.entity.Application;

import java.util.UUID;

public record ApplicationContext(
        UUID applicationId,
        String applicationName,
        String senderAddress,
        String preferredProvider,
        int rateLimitPerHour,
        int recipientRateLimitPerHour,
        int maxRetryAttempts,
        int retryBaseDelaySecs,
        double retryBackoffMultiplier
) {

    public static ApplicationContext fromApplication(Application app) {
        return new ApplicationContext(
                app.getId(),
                app.getName(),
                app.getDefaultSender(),
                app.getPreferredProvider(),
                app.getRateLimitPerHour(),
                app.getRecipientRateLimitPerHour(),
                app.getMaxRetryAttempts(),
                app.getRetryBaseDelaySecs(),
                app.getRetryBackoffMultiplier()
        );
    }
}

