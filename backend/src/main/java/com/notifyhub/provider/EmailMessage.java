package com.notifyhub.provider;

public record EmailMessage(
        String from,
        String to,
        String subject,
        String body
) {

    public static EmailMessage of(String from, String to, String subject, String body) {
        return new EmailMessage(from, to, subject, body);
    }
}

