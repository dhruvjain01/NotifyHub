package com.notifyhub.provider;

import com.notifyhub.provider.exception.ProviderException;

public interface EmailProvider {

    void send(EmailMessage message) throws ProviderException;

    String name();

    boolean isHealthy();
}

