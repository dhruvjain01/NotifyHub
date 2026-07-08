package com.notifyhub.provider;

import com.notifyhub.notification.entity.NotificationExecution;
import com.notifyhub.notification.repository.NotificationExecutionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProviderHealthInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProviderHealthInitializer.class);

    private final NotificationExecutionRepository executionRepository;
    private final ProviderHealthTracker healthTracker;

    public ProviderHealthInitializer(NotificationExecutionRepository executionRepository,
                                     ProviderHealthTracker healthTracker) {
        this.executionRepository = executionRepository;
        this.healthTracker = healthTracker;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<NotificationExecution> allExecutions = executionRepository.findAll();

        int seeded = 0;
        for (NotificationExecution execution : allExecutions) {
            String provider = execution.getProviderUsed();
            if (provider == null || provider.isBlank()) {
                continue;
            }

            if ("SUCCESS".equalsIgnoreCase(execution.getOutcome())) {
                healthTracker.recordSuccess(provider);
            } else {
                healthTracker.recordFailure(provider);
            }
            seeded++;
        }

        log.info("ProviderHealthTracker seeded with {} execution records", seeded);
    }
}

