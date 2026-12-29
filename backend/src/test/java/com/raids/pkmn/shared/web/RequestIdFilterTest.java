package com.raids.pkmn.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Tests unitarios del filtro de correlación (change add-backend-observability,
 * spec backend-observability): reuso del header válido, generación cuando falta
 * o es inválido, eco en la respuesta y limpieza del MDC.
 */
class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void generatesUuidRequestIdWhenHeaderIsMissing() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcDuringChain = new AtomicReference<>();

        filter.doFilter(new MockHttpServletRequest(), response, chainThatCapturesMdc(mdcDuringChain));

        String requestId = response.getHeader(RequestIdFilter.HEADER_NAME);
        assertThat(requestId).isEqualTo(UUID.fromString(requestId).toString());
        assertThat(mdcDuringChain.get()).isEqualTo(requestId);
        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void reusesValidIncomingRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER_NAME, "proxy-correlation_42.v2");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcDuringChain = new AtomicReference<>();

        filter.doFilter(request, response, chainThatCapturesMdc(mdcDuringChain));

        assertThat(response.getHeader(RequestIdFilter.HEADER_NAME)).isEqualTo("proxy-correlation_42.v2");
        assertThat(mdcDuringChain.get()).isEqualTo("proxy-correlation_42.v2");
    }

    @Test
    void replacesInvalidRequestIdWithGeneratedUuid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER_NAME, "bad id\nwith controls");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, chainThatCapturesMdc(new AtomicReference<>()));

        String requestId = response.getHeader(RequestIdFilter.HEADER_NAME);
        assertThat(requestId).isEqualTo(UUID.fromString(requestId).toString());
    }

    @Test
    void replacesOversizedRequestIdWithGeneratedUuid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER_NAME, "x".repeat(129));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, chainThatCapturesMdc(new AtomicReference<>()));

        String requestId = response.getHeader(RequestIdFilter.HEADER_NAME);
        assertThat(requestId).isEqualTo(UUID.fromString(requestId).toString());
    }

    @Test
    void clearsMdcEvenWhenTheChainThrows() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain failing = (req, res) -> {
            throw new ServletException("fallo de prueba");
        };

        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest(), response, failing))
                .isInstanceOf(ServletException.class);

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }

    private static FilterChain chainThatCapturesMdc(AtomicReference<String> capture) {
        return (req, res) -> capture.set(MDC.get(RequestIdFilter.MDC_KEY));
    }
}
