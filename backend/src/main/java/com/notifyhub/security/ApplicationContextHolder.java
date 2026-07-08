package com.notifyhub.security;

public final class ApplicationContextHolder {

    private static final ThreadLocal<ApplicationContext> CONTEXT = new ThreadLocal<>();

    private ApplicationContextHolder() {
        // Utility class — prevent instantiation
    }

    public static void set(ApplicationContext context) {
        CONTEXT.set(context);
    }

    public static ApplicationContext get() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}

