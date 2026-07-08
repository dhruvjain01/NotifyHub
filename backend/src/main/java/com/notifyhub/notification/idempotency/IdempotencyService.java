package com.notifyhub.notification.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notifyhub.common.exception.IdempotencyConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class IdempotencyService {

    private static final long EXPIRATION_HOURS = 24;

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyKeyRepository idempotencyKeyRepository, ObjectMapper objectMapper) {
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public IdempotencyResult check(UUID applicationId, String key, String recipient,
                                   String templateName, Map<String, Object> variables) {
        String requestHash = computeHash(recipient, templateName, variables);
        return checkWithHash(applicationId, key, requestHash);
    }

    @Transactional(readOnly = true)
    public IdempotencyResult check(UUID applicationId, String key, String requestHash) {
        return checkWithHash(applicationId, key, requestHash);
    }

    private IdempotencyResult checkWithHash(UUID applicationId, String key, String requestHash) {
        Optional<IdempotencyKey> existing = idempotencyKeyRepository.findByApplicationIdAndKey(applicationId, key);

        if (existing.isPresent()) {
            IdempotencyKey record = existing.get();
            if (requestHash.equals(record.getRequestHash())) {
                return IdempotencyResult.duplicate(record.getResponseBody(), record.getResponseStatus());
            } else {
                throw new IdempotencyConflictException(
                        "Idempotency key '" + key + "' already used with a different request payload");
            }
        }

        return IdempotencyResult.proceed();
    }

    @Transactional
    public void store(UUID applicationId, String key, UUID notificationId,
                      String requestHash, String responseBody, int responseStatus) {
        Instant now = Instant.now();
        IdempotencyKey idempotencyKey = IdempotencyKey.builder()
                .applicationId(applicationId)
                .key(key)
                .notificationId(notificationId)
                .requestHash(requestHash)
                .responseBody(responseBody)
                .responseStatus(responseStatus)
                .createdAt(now)
                .expiresAt(now.plus(EXPIRATION_HOURS, ChronoUnit.HOURS))
                .build();

        idempotencyKeyRepository.save(idempotencyKey);
    }

    public String computeHash(String recipient, String templateName, Map<String, Object> variables) {
        String variablesJson = serializeVariables(variables);
        String payload = recipient + "|" + templateName + "|" + variablesJson;

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    private String serializeVariables(Map<String, Object> variables) {
        if (variables == null || variables.isEmpty()) {
            return "{}";
        }
        try {
            // Use TreeMap to ensure deterministic key ordering
            TreeMap<String, Object> sorted = new TreeMap<>(variables);
            return objectMapper.writeValueAsString(sorted);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to serialize variables to JSON", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder(2 * bytes.length);
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}

