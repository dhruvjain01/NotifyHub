package com.notifyhub.provider.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.notifyhub.config.NotifyHubProperties;
import com.notifyhub.provider.EmailMessage;
import com.notifyhub.provider.EmailProvider;
import com.notifyhub.provider.exception.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

@Service
public class BrevoEmailProvider implements EmailProvider {

    private static final Logger log = LoggerFactory.getLogger(BrevoEmailProvider.class);
    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final NotifyHubProperties.Provider.Brevo brevoConfig;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Autowired
    public BrevoEmailProvider(NotifyHubProperties properties, ObjectMapper objectMapper) {
        this.brevoConfig = properties.getProvider().getBrevo();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    BrevoEmailProvider(NotifyHubProperties.Provider.Brevo brevoConfig, ObjectMapper objectMapper, HttpClient httpClient) {
        this.brevoConfig = brevoConfig;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public void send(EmailMessage message) throws ProviderException {
        String apiKey = brevoConfig.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new ProviderAuthException("Brevo API key is not configured");
        }

        String requestBody = buildRequestBody(message);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BREVO_API_URL))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("api-key", apiKey)
                .timeout(REQUEST_TIMEOUT)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            handleResponse(response);
        } catch (HttpTimeoutException e) {
            throw new ProviderTimeoutException("Brevo API request timed out", e);
        } catch (ConnectException e) {
            throw new ProviderNetworkException("Failed to connect to Brevo API", e);
        } catch (IOException e) {
            throw new ProviderNetworkException("Network error communicating with Brevo API", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProviderNetworkException("Brevo API request was interrupted", e);
        }
    }

    @Override
    public String name() {
        return "brevo";
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    private String buildRequestBody(EmailMessage message) {
        ObjectNode root = objectMapper.createObjectNode();

        // Sender
        ObjectNode sender = objectMapper.createObjectNode();
        String fromAddress = message.from() != null ? message.from() : brevoConfig.getFrom();
        sender.put("email", fromAddress);
        root.set("sender", sender);

        // Recipients
        ArrayNode toArray = objectMapper.createArrayNode();
        ObjectNode recipient = objectMapper.createObjectNode();
        recipient.put("email", message.to());
        toArray.add(recipient);
        root.set("to", toArray);

        // Subject and body
        root.put("subject", message.subject());
        root.put("htmlContent", message.body());

        return root.toString();
    }

    private void handleResponse(HttpResponse<String> response) {
        int statusCode = response.statusCode();

        if (statusCode >= 200 && statusCode < 300) {
            log.debug("Brevo email sent successfully, status: {}", statusCode);
            return;
        }

        String responseBody = response.body();
        log.warn("Brevo API returned error status {}: {}", statusCode, responseBody);

        if (statusCode == 400) {
            if (containsInvalidRecipient(responseBody)) {
                throw new InvalidRecipientException(
                        "Brevo rejected recipient as invalid: " + responseBody);
            }
            throw new ProviderTemporaryException(
                    "Brevo API bad request (status 400): " + responseBody);
        }

        if (statusCode == 401 || statusCode == 403) {
            throw new ProviderAuthException(
                    "Brevo API authentication failed (status " + statusCode + "): " + responseBody);
        }

        if (statusCode == 429) {
            throw new ProviderTemporaryException(
                    "Brevo API rate limit exceeded (status 429): " + responseBody);
        }

        if (statusCode >= 500) {
            throw new ProviderTemporaryException(
                    "Brevo API server error (status " + statusCode + "): " + responseBody);
        }

        // Any other unexpected status
        throw new ProviderTemporaryException(
                "Brevo API unexpected response (status " + statusCode + "): " + responseBody);
    }

    private boolean containsInvalidRecipient(String responseBody) {
        if (responseBody == null) {
            return false;
        }
        String lower = responseBody.toLowerCase();
        return lower.contains("invalid") &&
                (lower.contains("email") || lower.contains("recipient"));
    }
}

