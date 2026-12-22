package com.raids.pkmn.raid.adapter.in.web;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientAutoConfiguration;
import org.springframework.boot.security.oauth2.client.autoconfigure.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;
import com.raids.pkmn.raid.adapter.out.streaming.RaidEventStreamRegistry;
import com.raids.pkmn.raid.application.RaidReadService;
import com.raids.pkmn.raid.application.RaidWriteService;

/**
 * Tests de las restricciones de Bean Validation del cuerpo de creación de
 * raids (change add-raid-request-validation): los cuerpos que incumplen las
 * restricciones de {@link RaidCreateRequest} se rechazan con 400 y
 * {@code ErrorResponse}, sin llegar a invocar al servicio.
 *
 * Slice {@code @WebMvcTest} con el servicio mockeado: no necesita la base de
 * datos de desarrollo (a diferencia de {@link RaidControllerTest}, que
 * integra contra PostgreSQL). Se excluyen las autoconfiguraciones del cliente
 * OAuth2: el slice no carga la configuración de seguridad de la aplicación
 * (que aporta el {@code HttpSecurity} que esas autoconfiguraciones esperan)
 * y la seguridad real se prueba en {@code KeycloakSecurityConfigTest}.
 */
@WebMvcTest(
        controllers = RaidController.class,
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class,
        })
@AutoConfigureMockMvc
class RaidCreateRequestValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RaidWriteService writeService;

    @MockitoBean
    private RaidReadService readService;

    @MockitoBean
    private RaidEventStreamRegistry eventStream;

    /** Cuerpo válido de referencia; cada prueba rompe una única restricción. */
    private Map<String, Object> validBody() {
        Map<String, Object> body = new HashMap<>();
        body.put("gymId", UUID.randomUUID().toString());
        body.put("bossId", 25);
        body.put("bossName", "Dratini");
        body.put("bossTypes", List.of("dragon"));
        body.put("bossShiny", false);
        body.put("bossDark", false);
        body.put("levelId", UUID.randomUUID().toString());
        body.put("gymColor", "yellow");
        body.put("weatherBoosted", false);
        body.put("round", 1);
        body.put("initialConfirmed", 1);
        body.put("raidTime", OffsetDateTime.now().plusMinutes(30).toString());
        return body;
    }

    /**
     * Un cuerpo inválido debe responder 400 con la forma {@code ErrorResponse}
     * estándar de la API y no debe llegar a invocarse el servicio.
     */
    private void expectRejected(Map<String, Object> body) throws Exception {
        mockMvc.perform(post("/api/v1/raids")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(writeService, readService);
    }

    @Test
    void rejectsBodyWithoutBossName() throws Exception {
        Map<String, Object> body = validBody();
        body.put("bossName", null);
        expectRejected(body);
    }

    @Test
    void rejectsBodyWithoutGymColor() throws Exception {
        Map<String, Object> body = validBody();
        body.put("gymColor", null);
        expectRejected(body);
    }

    @Test
    void rejectsBodyWithoutRaidTime() throws Exception {
        Map<String, Object> body = validBody();
        body.put("raidTime", null);
        expectRejected(body);
    }

    @Test
    void rejectsRoundBelowMinimum() throws Exception {
        Map<String, Object> body = validBody();
        body.put("round", 0);
        expectRejected(body);
    }

    @Test
    void rejectsRoundAboveMaximum() throws Exception {
        Map<String, Object> body = validBody();
        body.put("round", 7);
        expectRejected(body);
    }

    @Test
    void rejectsNegativeInitialConfirmed() throws Exception {
        Map<String, Object> body = validBody();
        body.put("initialConfirmed", -99);
        expectRejected(body);
    }

    @Test
    void rejectsInitialConfirmedAboveMaximum() throws Exception {
        Map<String, Object> body = validBody();
        body.put("initialConfirmed", 21);
        expectRejected(body);
    }

    @Test
    void rejectsNonPositiveBossId() throws Exception {
        Map<String, Object> body = validBody();
        body.put("bossId", -5);
        expectRejected(body);
    }

    @Test
    void rejectsOversizedBossName() throws Exception {
        Map<String, Object> body = validBody();
        body.put("bossName", "x".repeat(256));
        expectRejected(body);
    }

    @Test
    void rejectsOversizedGymColor() throws Exception {
        Map<String, Object> body = validBody();
        body.put("gymColor", "morado-claro");
        expectRejected(body);
    }

    @ParameterizedTest
    @ValueSource(strings = {"morado", "BLUE", ""})
    void rejectsGymColorOutsideAllowedValues(String gymColor) throws Exception {
        Map<String, Object> body = validBody();
        body.put("gymColor", gymColor);
        expectRejected(body);
    }

    @Test
    void rejectsMoreThanTwoBossTypes() throws Exception {
        Map<String, Object> body = validBody();
        body.put("bossTypes", List.of("dragon", "flying", "fire"));
        expectRejected(body);
    }
}