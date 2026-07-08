package com.notifyhub.common.exception;

import com.notifyhub.common.dto.ErrorResponse;
import com.notifyhub.common.dto.ErrorResponse.ErrorDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String REQUEST_ID_MDC_KEY = "requestId";

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleRateLimitExceeded(RateLimitExceededException ex) {
        log.warn("Rate limit exceeded: {}", ex.getMessage());

        Map<String, Object> details = ex.getDetails().isEmpty() ? null : new HashMap<>(ex.getDetails());
        ErrorResponse response = buildErrorResponse(ex.getCode(), ex.getMessage(), details);

        return ResponseEntity.status(ex.getHttpStatus())
                .header("Retry-After", String.valueOf(ex.getRetryAfterSeconds()))
                .body(response);
    }

    @ExceptionHandler(InvalidTemplateVarsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTemplateVars(InvalidTemplateVarsException ex) {
        log.warn("Invalid template variables: {}", ex.getMessage());

        Map<String, Object> details = Map.of("missingVariables", ex.getMissingVariables());
        ErrorResponse response = buildErrorResponse(ex.getCode(), ex.getMessage(), details);

        return ResponseEntity.status(ex.getHttpStatus()).body(response);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(ValidationException ex) {
        log.warn("Validation error: {}", ex.getMessage());

        Map<String, Object> details = null;
        if (!ex.getFieldErrors().isEmpty()) {
            List<Map<String, String>> fields = ex.getFieldErrors().entrySet().stream()
                    .map(entry -> Map.of("field", entry.getKey(), "reason", entry.getValue()))
                    .toList();
            details = Map.of("fields", fields);
        }

        ErrorResponse response = buildErrorResponse(ex.getCode(), ex.getMessage(), details);
        return ResponseEntity.status(ex.getHttpStatus()).body(response);
    }

    @ExceptionHandler(PlatformException.class)
    public ResponseEntity<ErrorResponse> handlePlatformException(PlatformException ex) {
        log.warn("Platform exception [{}]: {}", ex.getCode(), ex.getMessage());

        ErrorResponse response = buildErrorResponse(ex.getCode(), ex.getMessage(), null);
        return ResponseEntity.status(ex.getHttpStatus()).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        log.warn("Method argument validation failed: {}", ex.getMessage());

        List<Map<String, String>> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> Map.of(
                        "field", fieldError.getField(),
                        "reason", fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : "invalid"
                ))
                .toList();

        Map<String, Object> details = Map.of("fields", fields);
        ErrorResponse response = buildErrorResponse("VALIDATION_ERROR", "Request validation failed", details);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        log.warn("HTTP message not readable: {}", ex.getMessage());

        ErrorResponse response = buildErrorResponse("VALIDATION_ERROR", "Malformed request body", null);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);

        ErrorResponse response = buildErrorResponse("INTERNAL_ERROR", "An unexpected error occurred", null);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    private ErrorResponse buildErrorResponse(String code, String message, Map<String, Object> details) {
        ErrorDetail errorDetail = new ErrorDetail(code, message, details);
        String requestId = MDC.get(REQUEST_ID_MDC_KEY);
        return new ErrorResponse(errorDetail, Instant.now(), requestId);
    }
}

