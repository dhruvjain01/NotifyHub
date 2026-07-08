package com.notifyhub.security;

public interface ApplicationResolver {

    ApplicationContext resolve(String apiKeyRaw);
}

