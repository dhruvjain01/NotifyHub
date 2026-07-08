package com.notifyhub.provider;

import com.notifyhub.common.exception.ProviderUnavailableException;
import com.notifyhub.security.ApplicationContext;

public interface ProviderSelector {

    EmailProvider select(ApplicationContext context) throws ProviderUnavailableException;
}

