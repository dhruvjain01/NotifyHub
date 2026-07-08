package com.notifyhub.common.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void shouldGenerateRequestIdAndSetOnResponseHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {});

        String headerValue = response.getHeader("X-Request-Id");
        assertNotNull(headerValue);
        assertDoesNotThrow(() -> UUID.fromString(headerValue));
    }

    @Test
    void shouldSetRequestIdInMdcDuringFilterChain() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> capturedMdcValue = new AtomicReference<>();

        filter.doFilterInternal(request, response, (req, res) -> {
            capturedMdcValue.set(MDC.get("requestId"));
        });

        assertNotNull(capturedMdcValue.get());
        assertDoesNotThrow(() -> UUID.fromString(capturedMdcValue.get()));
    }

    @Test
    void shouldClearMdcAfterRequestCompletes() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, (req, res) -> {});

        assertNull(MDC.get("requestId"));
    }

    @Test
    void shouldClearMdcEvenWhenFilterChainThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain throwingChain = (req, res) -> {
            throw new ServletException("simulated failure");
        };

        assertThrows(ServletException.class,
                () -> filter.doFilterInternal(request, response, throwingChain));
        assertNull(MDC.get("requestId"));
    }

    @Test
    void shouldMatchMdcValueToResponseHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> capturedMdcValue = new AtomicReference<>();

        filter.doFilterInternal(request, response, (req, res) -> {
            capturedMdcValue.set(MDC.get("requestId"));
        });

        assertEquals(capturedMdcValue.get(), response.getHeader("X-Request-Id"));
    }

    @Test
    void shouldGenerateUniqueRequestIdPerRequest() throws ServletException, IOException {
        MockHttpServletRequest request1 = new MockHttpServletRequest();
        MockHttpServletResponse response1 = new MockHttpServletResponse();
        MockHttpServletRequest request2 = new MockHttpServletRequest();
        MockHttpServletResponse response2 = new MockHttpServletResponse();

        filter.doFilterInternal(request1, response1, (req, res) -> {});
        filter.doFilterInternal(request2, response2, (req, res) -> {});

        assertNotEquals(response1.getHeader("X-Request-Id"), response2.getHeader("X-Request-Id"));
    }
}
