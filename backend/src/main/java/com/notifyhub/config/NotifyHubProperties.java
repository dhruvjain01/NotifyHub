package com.notifyhub.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "notifyhub")
public class NotifyHubProperties {

    private Jwt jwt = new Jwt();
    private Provider provider = new Provider();
    private Scheduler scheduler = new Scheduler();
    private Retry retry = new Retry();
    private RateLimit rateLimit = new RateLimit();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long accessExpiration = 1800000; // 30 minutes in ms
        private long refreshExpiration = 604800000; // 7 days in ms
    }

    @Getter
    @Setter
    public static class Provider {
        private String defaultProvider = "smtp";
        private Smtp smtp = new Smtp();
        private Brevo brevo = new Brevo();
        private Health health = new Health();

        @Getter
        @Setter
        public static class Smtp {
            private String host;
            private int port = 587;
            private String username;
            private String password;
            private String from;
        }

        @Getter
        @Setter
        public static class Brevo {
            private String apiKey;
            private String from;
        }

        @Getter
        @Setter
        public static class Health {
            private long windowDurationSeconds = 300; // 5 minutes
            private double threshold = 0.80; // 80% success rate
            private int minimumAttempts = 5;
        }
    }

    @Getter
    @Setter
    public static class Scheduler {
        private long scheduledPollInterval = 15000; // 15 seconds in ms
        private long retryPollInterval = 15000; // 15 seconds in ms
        private long cleanupInterval = 3600000; // 60 minutes in ms
    }

    @Getter
    @Setter
    public static class Retry {
        private int maxAttempts = 3;
        private int baseDelay = 60; // seconds
        private double backoffMultiplier = 2.0;
    }

    @Getter
    @Setter
    public static class RateLimit {
        private int appLimitPerHour = 1000;
        private int recipientLimitPerHour = 10;
    }
}
