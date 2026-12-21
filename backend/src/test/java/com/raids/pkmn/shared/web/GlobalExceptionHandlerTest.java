package com.raids.pkmn.shared.web;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientAutoConfiguration;
import org.springframework.boot.security.oauth2.client.autoconfigure.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.raids.pkmn.raid.adapter.out.streaming.RaidEventStreamRegistry;
import com.raids.pkmn.raid.application.RaidReadService;
import com.raids.pkmn.raid.application.RaidWriteService;
import com.raids.pkmn.raid.adapter.in.web.RaidController;

/**
 * Tests del contrato de forma de error de la API (change harden-backend-robustness,
 * spec {@code api-error-handling}): una excepción inesperada responde 500 con
 * mensaje genérico sin filtrar detalles internos, y las excepciones de framework
 * que transportan su propio status (ruta inexistente → 404, JSON malformado → 400)
 * conservan ese status en vez de degradarse a 500.
 *
 * Slice {@code @WebMvcTest} con el servicio mockeado (mismo patrón que
 * {@code RaidCreateRequestValidationTest}): no necesita base de datos.
 */
@WebMvcTest(
        controllers = RaidController.class,
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class,
        })
@AutoConfigureMockMvc
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RaidReadService raidService;

    @MockitoBean
    private RaidWriteService writeService;

    @MockitoBean
    private RaidEventStreamRegistry eventStream;

    /**
     * Una excepción inesperada del servicio debe responder 500 con la forma
     * {@code ErrorResponse} y un mensaje genérico: el mensaje interno de la
     * excepción no se filtra al cliente (diseño D7).
     */
    @Test
    void unexpectedExceptionReturnsGeneric500WithoutInternalDetails() throws Exception {
        when(raidService.listActive(anyString(), anyInt(), anyInt()))
                .thenThrow(new IllegalStateException("detalle interno que no debe filtrarse"));

        mockMvc.perform(get("/api/v1/raids")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Error interno del servidor"));
    }

    /**
     * Regresión: una ruta inexistente debe seguir respondiendo 404 (la excepción de
     * framework conserva su status) y no el 500 genérico del catch-all.
     */
    @Test
    void unknownRouteStillReturns404NotGeneric500() throws Exception {
        mockMvc.perform(get("/api/v1/ruta-inexistente")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    /**
     * Un cuerpo JSON ilegible debe seguir respondiendo 400 (excepción de framework
     * mapeada explícitamente en el handler genérico) y no el 500 genérico.
     */
    @Test
    void malformedJsonBodyStillReturns400NotGeneric500() throws Exception {
        mockMvc.perform(post("/api/v1/raids")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{json-ilegible"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}