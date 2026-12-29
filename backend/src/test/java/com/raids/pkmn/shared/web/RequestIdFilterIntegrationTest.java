package com.raids.pkmn.shared.web;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientAutoConfiguration;
import org.springframework.boot.security.oauth2.client.autoconfigure.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.raids.pkmn.raid.adapter.out.streaming.RaidEventStreamRegistry;
import com.raids.pkmn.raid.application.RaidReadService;
import com.raids.pkmn.raid.application.RaidWriteService;

/**
 * Verificación de integración del {@code requestId} (change add-backend-observability,
 * task 2.2, spec backend-observability): una petición real atraviesa la cadena de
 * filtros completa y el log emitido durante su procesamiento lleva el mismo
 * identificador que se refleja en la respuesta.
 *
 * <p>Slice {@code @WebMvcTest} con el servicio mockeado (mismo patrón que
 * {@code GlobalExceptionHandlerTest}): el log por petición se produce en la ruta de
 * error inesperado de {@link GlobalExceptionHandler} (500 con {@code log.error}),
 * disparada de forma determinista con un servicio que lanza {@code IllegalStateException}.
 * No necesita base de datos.
 */
@WebMvcTest(
        controllers = com.raids.pkmn.raid.adapter.in.web.RaidController.class,
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class,
        })
@AutoConfigureMockMvc
@Import(RequestIdFilter.class)
class RequestIdFilterIntegrationTest {

    /** Usuario autenticado para alcanzar el controlador (convención del proyecto). */
    private static final RequestPostProcessor AUTHENTICATED =
            SecurityMockMvcRequestPostProcessors.user("test-user");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RaidReadService raidService;

    @MockitoBean
    private RaidWriteService writeService;

    @MockitoBean
    private RaidEventStreamRegistry eventStream;

    private final ListAppender<ILoggingEvent> logAppender = new ListAppender<>();

    @BeforeEach
    void attachLogAppender() {
        logAppender.start();
        ((Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class)).addAppender(logAppender);
    }

    @AfterEach
    void detachLogAppender() {
        ((Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class)).detachAppender(logAppender);
        logAppender.stop();
    }

    /**
     * Petición con {@code X-Request-Id} válido: se reusa en la respuesta y el log
     * del error inesperado lleva el mismo identificador en el MDC.
     */
    @Test
    void responseAndLogsCarryTheIncomingRequestId() throws Exception {
        when(raidService.listActive(anyString(), anyInt(), anyInt()))
                .thenThrow(new IllegalStateException("boom de prueba"));

        mockMvc.perform(get("/api/v1/raids")
                        .with(AUTHENTICATED)
                        .header(RequestIdFilter.HEADER_NAME, "correlacion-test-1"))
                .andExpect(status().isInternalServerError())
                .andExpect(header().string(RequestIdFilter.HEADER_NAME, "correlacion-test-1"));

        assertThat(logAppender.list).anySatisfy(event ->
                assertThat(event.getMDCPropertyMap())
                        .containsEntry(RequestIdFilter.MDC_KEY, "correlacion-test-1"));
    }

    /**
     * Petición sin {@code X-Request-Id}: se genera un UUID, se refleja en la
     * respuesta y el log del error inesperado lo lleva en el MDC.
     */
    @Test
    void responseAndLogsCarryTheGeneratedRequestId() throws Exception {
        when(raidService.listActive(anyString(), anyInt(), anyInt()))
                .thenThrow(new IllegalStateException("boom de prueba"));

        MvcResult result = mockMvc.perform(get("/api/v1/raids")
                        .with(AUTHENTICATED))
                .andExpect(status().isInternalServerError())
                .andReturn();

        String requestId = result.getResponse().getHeader(RequestIdFilter.HEADER_NAME);
        assertThat(requestId).isEqualTo(UUID.fromString(requestId).toString());

        assertThat(logAppender.list).anySatisfy(event ->
                assertThat(event.getMDCPropertyMap())
                        .containsEntry(RequestIdFilter.MDC_KEY, requestId));
    }
}
