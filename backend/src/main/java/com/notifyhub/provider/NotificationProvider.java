package com.notifyhub.provider;

import com.notifyhub.provider.exception.ProviderException;
import com.notifyhub.security.ApplicationContext;

public interface NotificationProvider {

    void send(EmailMessage message, ApplicationContext context) throws ProviderException;
}

