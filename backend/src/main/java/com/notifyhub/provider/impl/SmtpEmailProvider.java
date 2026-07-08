package com.notifyhub.provider.impl;

import com.notifyhub.provider.EmailMessage;
import com.notifyhub.provider.EmailProvider;
import com.notifyhub.provider.exception.InvalidRecipientException;
import com.notifyhub.provider.exception.ProviderAuthException;
import com.notifyhub.provider.exception.ProviderNetworkException;
import com.notifyhub.provider.exception.ProviderTemporaryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.net.ConnectException;
import java.net.UnknownHostException;

@Component("smtpEmailProvider")
public class SmtpEmailProvider implements EmailProvider {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailProvider.class);

    private final JavaMailSender mailSender;

    public SmtpEmailProvider(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void send(EmailMessage message) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, false, "UTF-8");
            helper.setFrom(message.from());
            helper.setTo(message.to());
            helper.setSubject(message.subject());
            helper.setText(message.body(), false);

            mailSender.send(mimeMessage);
            log.debug("Email sent successfully via SMTP to {}", message.to());
        } catch (MailAuthenticationException ex) {
            throw new ProviderAuthException("SMTP authentication failed: " + ex.getMessage(), ex);
        } catch (MailSendException ex) {
            throw mapMailSendException(ex);
        } catch (MailException ex) {
            throw new ProviderTemporaryException("SMTP delivery failed: " + ex.getMessage(), ex);
        } catch (MessagingException ex) {
            throw mapMessagingException(ex);
        }
    }

    @Override
    public String name() {
        return "smtp";
    }

    @Override
    public boolean isHealthy() {
        // Health tracking is managed by ProviderHealthTracker
        return true;
    }

    private RuntimeException mapMailSendException(MailSendException ex) {
        // Check failed messages for address exceptions
        if (ex.getFailedMessages() != null) {
            for (Exception nested : ex.getFailedMessages().values()) {
                if (nested instanceof AddressException) {
                    return new InvalidRecipientException(
                            "Invalid recipient address: " + nested.getMessage(), nested);
                }
            }
        }

        // Check cause chain for connection/network issues
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof ConnectException || cause instanceof UnknownHostException) {
                return new ProviderNetworkException(
                        "SMTP connection failed: " + cause.getMessage(), ex);
            }
            if (cause instanceof AddressException) {
                return new InvalidRecipientException(
                        "Invalid recipient address: " + cause.getMessage(), cause);
            }
            cause = cause.getCause();
        }

        // Check message exception causes in failed messages
        if (ex.getMessageExceptions() != null) {
            for (Exception msgEx : ex.getMessageExceptions()) {
                if (msgEx instanceof AddressException) {
                    return new InvalidRecipientException(
                            "Invalid recipient address: " + msgEx.getMessage(), msgEx);
                }
                Throwable msgCause = msgEx.getCause();
                while (msgCause != null) {
                    if (msgCause instanceof ConnectException || msgCause instanceof UnknownHostException) {
                        return new ProviderNetworkException(
                                "SMTP connection failed: " + msgCause.getMessage(), ex);
                    }
                    msgCause = msgCause.getCause();
                }
            }
        }

        // Default: treat as temporary/transient
        return new ProviderTemporaryException("SMTP send failed: " + ex.getMessage(), ex);
    }

    private RuntimeException mapMessagingException(MessagingException ex) {
        if (ex instanceof AddressException) {
            return new InvalidRecipientException(
                    "Invalid email address: " + ex.getMessage(), ex);
        }
        // Check cause chain
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof AddressException) {
                return new InvalidRecipientException(
                        "Invalid email address: " + cause.getMessage(), cause);
            }
            cause = cause.getCause();
        }
        return new ProviderTemporaryException("SMTP messaging error: " + ex.getMessage(), ex);
    }
}

