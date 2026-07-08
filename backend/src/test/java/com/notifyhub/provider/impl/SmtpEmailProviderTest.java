package com.notifyhub.provider.impl;

import com.notifyhub.provider.EmailMessage;
import com.notifyhub.provider.exception.InvalidRecipientException;
import com.notifyhub.provider.exception.ProviderAuthException;
import com.notifyhub.provider.exception.ProviderNetworkException;
import com.notifyhub.provider.exception.ProviderTemporaryException;
import jakarta.mail.Session;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.net.ConnectException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmtpEmailProviderTest {

    @Mock
    private JavaMailSender mailSender;

    private SmtpEmailProvider provider;

    @BeforeEach
    void setUp() {
        provider = new SmtpEmailProvider(mailSender);
    }

    @Test
    void name_shouldReturnSmtp() {
        assertThat(provider.name()).isEqualTo("smtp");
    }

    @Test
    void isHealthy_shouldAlwaysReturnTrue() {
        assertThat(provider.isHealthy()).isTrue();
    }

    @Test
    void send_shouldCreateAndSendMimeMessage() throws Exception {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        EmailMessage message = EmailMessage.of(
                "sender@example.com", "recipient@example.com", "Test Subject", "Test Body");

        provider.send(message);

        verify(mailSender).createMimeMessage();
        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void send_shouldThrowProviderAuthException_whenAuthenticationFails() {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailAuthenticationException("Invalid credentials"))
                .when(mailSender).send(any(MimeMessage.class));

        EmailMessage message = EmailMessage.of(
                "sender@example.com", "recipient@example.com", "Subject", "Body");

        assertThatThrownBy(() -> provider.send(message))
                .isInstanceOf(ProviderAuthException.class)
                .hasMessageContaining("SMTP authentication failed")
                .hasCauseInstanceOf(MailAuthenticationException.class);
    }

    @Test
    void send_shouldThrowProviderNetworkException_whenConnectionFails() {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        MailSendException sendException = new MailSendException(
                "Connection refused",
                new ConnectException("Connection refused"));
        doThrow(sendException).when(mailSender).send(any(MimeMessage.class));

        EmailMessage message = EmailMessage.of(
                "sender@example.com", "recipient@example.com", "Subject", "Body");

        assertThatThrownBy(() -> provider.send(message))
                .isInstanceOf(ProviderNetworkException.class)
                .hasMessageContaining("SMTP connection failed");
    }

    @Test
    void send_shouldThrowInvalidRecipientException_whenAddressExceptionInFailedMessages() {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        AddressException addressException = new AddressException("Invalid address");
        MailSendException sendException = new MailSendException(
                Map.of(mimeMessage, (Exception) addressException));
        doThrow(sendException).when(mailSender).send(any(MimeMessage.class));

        EmailMessage message = EmailMessage.of(
                "sender@example.com", "bad-address", "Subject", "Body");

        assertThatThrownBy(() -> provider.send(message))
                .isInstanceOf(InvalidRecipientException.class)
                .hasMessageContaining("Invalid recipient address");
    }

    @Test
    void send_shouldThrowProviderTemporaryException_whenGenericMailExceptionOccurs() {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        MailSendException sendException = new MailSendException("Unknown SMTP error");
        doThrow(sendException).when(mailSender).send(any(MimeMessage.class));

        EmailMessage message = EmailMessage.of(
                "sender@example.com", "recipient@example.com", "Subject", "Body");

        assertThatThrownBy(() -> provider.send(message))
                .isInstanceOf(ProviderTemporaryException.class)
                .hasMessageContaining("SMTP send failed");
    }

    @Test
    void send_shouldThrowInvalidRecipientException_whenAddressExceptionInCauseChain() {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        AddressException addressException = new AddressException("Invalid address syntax");
        MailSendException sendException = new MailSendException(
                "Send failed", addressException);
        doThrow(sendException).when(mailSender).send(any(MimeMessage.class));

        EmailMessage message = EmailMessage.of(
                "sender@example.com", "bad-address", "Subject", "Body");

        assertThatThrownBy(() -> provider.send(message))
                .isInstanceOf(InvalidRecipientException.class)
                .hasMessageContaining("Invalid recipient address");
    }
}
