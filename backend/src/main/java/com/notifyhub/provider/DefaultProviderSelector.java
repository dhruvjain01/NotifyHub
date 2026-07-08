package com.notifyhub.provider;

import com.notifyhub.common.exception.ProviderUnavailableException;
import com.notifyhub.config.NotifyHubProperties;
import com.notifyhub.security.ApplicationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class DefaultProviderSelector implements ProviderSelector {

    private static final Logger log = LoggerFactory.getLogger(DefaultProviderSelector.class);

    private final Map<String, EmailProvider> providersByName;
    private final ProviderHealthTracker healthTracker;
    private final NotifyHubProperties properties;

    public DefaultProviderSelector(List<EmailProvider> providers,
                                   ProviderHealthTracker healthTracker,
                                   NotifyHubProperties properties) {
        this.providersByName = providers.stream()
                .collect(Collectors.toMap(EmailProvider::name, Function.identity()));
        this.healthTracker = healthTracker;
        this.properties = properties;

        log.info("Initialized DefaultProviderSelector with providers: {}", providersByName.keySet());
    }

    @Override
    public EmailProvider select(ApplicationContext context) throws ProviderUnavailableException {
        String providerName = resolveProviderName(context);
        EmailProvider provider = findProvider(providerName);
        checkHealth(providerName);
        return provider;
    }

    private String resolveProviderName(ApplicationContext context) {
        String preferred = context.preferredProvider();
        if (preferred != null && !preferred.isBlank()) {
            log.debug("Using application preferred provider: {}", preferred);
            return preferred;
        }
        String defaultProvider = properties.getProvider().getDefaultProvider();
        log.debug("No preferred provider configured, using platform default: {}", defaultProvider);
        return defaultProvider;
    }

    private EmailProvider findProvider(String providerName) {
        EmailProvider provider = providersByName.get(providerName);
        if (provider == null) {
            throw new ProviderUnavailableException(
                    "Provider '" + providerName + "' is not registered. Available providers: " + providersByName.keySet());
        }
        return provider;
    }

    private void checkHealth(String providerName) {
        if (!healthTracker.isHealthy(providerName)) {
            log.warn("Provider '{}' is degraded, rejecting selection", providerName);
            throw new ProviderUnavailableException("Provider '" + providerName + "' is degraded");
        }
    }
}

