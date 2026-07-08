package com.notifyhub.security;

import com.notifyhub.application.entity.Application;
import com.notifyhub.application.entity.ApplicationApiKey;
import com.notifyhub.application.entity.ApplicationStatus;
import com.notifyhub.application.repository.ApplicationApiKeyRepository;
import com.notifyhub.application.repository.ApplicationRepository;
import com.notifyhub.common.exception.ApplicationDisabledException;
import com.notifyhub.common.exception.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ApplicationResolverImpl implements ApplicationResolver {

    private final ApplicationApiKeyRepository apiKeyRepository;
    private final ApplicationRepository applicationRepository;

    public ApplicationResolverImpl(ApplicationApiKeyRepository apiKeyRepository,
                                   ApplicationRepository applicationRepository) {
        this.apiKeyRepository = apiKeyRepository;
        this.applicationRepository = applicationRepository;
    }

    @Override
    public ApplicationContext resolve(String apiKeyRaw) {
        // Iterate all active keys and find the one matching the raw key via BCrypt
        List<ApplicationApiKey> activeKeys = apiKeyRepository.findAllByActiveTrue();

        ApplicationApiKey matchedKey = activeKeys.stream()
                .filter(key -> BCrypt.checkpw(apiKeyRaw, key.getKeyHash()))
                .findFirst()
                .orElseThrow(() -> new AuthenticationException("Invalid API key"));

        // Load the application
        Application application = applicationRepository.findById(matchedKey.getApplicationId())
                .orElseThrow(() -> new AuthenticationException("Application not found for API key"));

        // Check application status
        if (application.getStatus() == ApplicationStatus.DISABLED) {
            throw new ApplicationDisabledException(
                    "Application '" + application.getName() + "' is disabled");
        }

        if (application.getStatus() == ApplicationStatus.DELETED) {
            throw new AuthenticationException("Application not found for API key");
        }

        // Build and return ApplicationContext
        return ApplicationContext.fromApplication(application);
    }
}

