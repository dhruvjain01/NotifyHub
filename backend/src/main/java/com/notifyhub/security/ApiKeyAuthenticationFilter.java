package com.notifyhub.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notifyhub.common.exception.ApplicationDisabledException;
import com.notifyhub.common.exception.AuthenticationException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-Key";
    private static final String PLATFORM_API_PREFIX = "/api/v1/";

    private final ApplicationResolver applicationResolver;
    private final ObjectMapper objectMapper;

    public ApiKeyAuthenticationFilter(ApplicationResolver applicationResolver, ObjectMapper objectMapper) {
        this.applicationResolver = applicationResolver;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        // Only apply this filter to /api/v1/** paths
        return !path.startsWith(PLATFORM_API_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String apiKey = request.getHeader(API_KEY_HEADER);

        // Missing API key
        if (apiKey == null || apiKey.isBlank()) {
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "AUTHENTICATION_FAILED", "Missing X-API-Key header");
            return;
        }

        try {
            // Resolve application context from API key
            ApplicationContext context = applicationResolver.resolve(apiKey);
            ApplicationContextHolder.set(context);

            // Continue the filter chain
            filterChain.doFilter(request, response);
        } catch (ApplicationDisabledException e) {
            writeErrorResponse(response, HttpServletResponse.SC_FORBIDDEN,
                    e.getCode(), e.getMessage());
        } catch (AuthenticationException e) {
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                    e.getCode(), e.getMessage());
        } finally {
            // Always clear the context to prevent ThreadLocal leaks
            ApplicationContextHolder.clear();
        }
    }

    private void writeErrorResponse(HttpServletResponse response, int status,
                                    String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", code);
        error.put("message", message);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", error);
        body.put("timestamp", Instant.now().toString());
        body.put("requestId", UUID.randomUUID().toString());

        objectMapper.writeValue(response.getWriter(), body);
    }
}

