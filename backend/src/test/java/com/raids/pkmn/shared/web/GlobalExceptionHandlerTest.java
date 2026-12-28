package com.raids.pkmn.shared.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientAutoConfiguration;
import org.springframework.boot.security.oauth2.client.autoconfigure.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.raids.pkmn.gym.domain.exception.InvalidGymException;
import com.raids.pkmn.raid.adapter.in.web.RaidController;
import com.raids.pkmn.raid.adapter.out.streaming.RaidEventStreamRegistry;
import com.raids.pkmn.raid.application.RaidReadService;
import com.raids.pkmn.raid.application.RaidWriteService;
import com.raids.pkmn.raid.domain.exception.InvalidRaidException;
import com.raids.pkmn.user.domain.exception.InvalidUserProfileException;

/**
 * Tests del contrato de forma de error de la API (change harden-backend-robustness,
 * spec {@code api-error-handling}): una excepción inesperada responde 500 con
 * mensaje genérico sin filtrar detalles internos, las excepciones de framework
 * que transportan su propio status (ruta inexistente → 404, JSON malformado → 400)
 * conservan ese status en vez de degradarse a 500, y los invariantes de dominio
 * incumplidos (change add-domain-invariants-raid-gym) responden 400 con su mensaje.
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
     * {@code ProblemDetail} y un mensaje genérico: el mensaje interno de la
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
                .andExpect(jsonPath("$.detail").value("Error interno del servidor"));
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
     * Un invariante de dominio de raid incumplido (change
     * add-domain-invariants-raid-gym) responde 400 con su mensaje en la forma
     * {@code ProblemDetail}: no se degrada al 500 genérico del catch-all.
     */
    @Test
    void invalidRaidDomainExceptionReturns400WithDomainMessage() throws Exception {
        when(writeService.create(any(), anyString()))
                .thenThrow(new InvalidRaidException("La ronda debe estar entre 1 y 6"));

        mockMvc.perform(post("/api/v1/raids")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user"))
                        .with(principal("test-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRaidBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("La ronda debe estar entre 1 y 6"));
    }

    /**
     * Un invariante de dominio de gimnasio incumplido responde 400 con su
     * mensaje, igual que los errores del borde web.
     */
    @Test
    void invalidGymDomainExceptionReturns400WithDomainMessage() throws Exception {
        when(writeService.create(any(), anyString()))
                .thenThrow(new InvalidGymException("La latitud debe estar entre -90 y 90"));

        mockMvc.perform(post("/api/v1/raids")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user"))
                        .with(principal("test-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRaidBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("La latitud debe estar entre -90 y 90"));
    }

    /**
     * Un invariante de dominio del perfil de usuario incumplido (change
     * add-user-profile) responde 400 con su mensaje, igual que los de raid y
     * gimnasio: no se degrada al 500 genérico del catch-all.
     */
    @Test
    void invalidUserProfileDomainExceptionReturns400WithDomainMessage() throws Exception {
        when(writeService.create(any(), anyString()))
                .thenThrow(new InvalidUserProfileException(
                        "La ciudad de preferencia no puede exceder 100 caracteres"));

        mockMvc.perform(post("/api/v1/raids")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user"))
                        .with(principal("test-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRaidBody()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(
                        "La ciudad de preferencia no puede exceder 100 caracteres"));
    }

    /**
     * Varias violaciones de validación de cuerpo (change
     * add-openapi-and-problem-detail): 400 con {@code detail} igual al primer
     * mensaje y la extensión {@code errors} con una entrada por cada violación
     * (campo + mensaje), en vez de quedarse en la primera.
     */
    @Test
    void invalidBodyReportsEveryValidationViolation() throws Exception {
        String body = "{\n"
                + "  \"gymId\": \"" + UUID.randomUUID() + "\",\n"
                + "  \"bossId\": 0,\n"
                + "  \"bossName\": \"Dratini\",\n"
                + "  \"bossTypes\": [\"dragon\"],\n"
                + "  \"bossShiny\": false,\n"
                + "  \"bossDark\": false,\n"
                + "  \"levelId\": \"" + UUID.randomUUID() + "\",\n"
                + "  \"gymColor\": \"yellow\",\n"
                + "  \"weatherBoosted\": false,\n"
                + "  \"round\": 99,\n"
                + "  \"initialConfirmed\": 1,\n"
                + "  \"raidTime\": \"" + OffsetDateTime.now().plusMinutes(30) + "\"\n"
                + "}";

        mockMvc.perform(post("/api/v1/raids")
                        .with(SecurityMockMvcRequestPostProcessors.user("test-user"))
                        .with(principal("test-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[?(@.field == 'bossId')].message").isNotEmpty())
                .andExpect(jsonPath("$.errors[?(@.field == 'round')].message").isNotEmpty());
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

    /**
     * Principal resuelto explícitamente: en este slice el postprocessor de
     * seguridad no resuelve el {@code Principal} del parámetro del controller y
     * se resuelve a mano para poder recorrer el flujo completo.
     */
    private static RequestPostProcessor principal(String username) {
        return request -> {
            request.setUserPrincipal(new UsernamePasswordAuthenticationToken(username, "n/a",
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))));
            return request;
        };
    }

    /**
     * Cuerpo válido de creación de raid para los tests del handler: la hora se
     * fija en el momento de la ejecución porque la ventana de publicación es
     * relativa al reloj del servidor.
     */
    private static String validRaidBody() {
        return "{\n"
                + "  \"gymId\": \"" + UUID.randomUUID() + "\",\n"
                + "  \"bossId\": 25,\n"
                + "  \"bossName\": \"Dratini\",\n"
                + "  \"bossTypes\": [\"dragon\"],\n"
                + "  \"bossShiny\": false,\n"
                + "  \"bossDark\": false,\n"
                + "  \"levelId\": \"" + UUID.randomUUID() + "\",\n"
                + "  \"gymColor\": \"yellow\",\n"
                + "  \"weatherBoosted\": false,\n"
                + "  \"round\": 1,\n"
                + "  \"initialConfirmed\": 1,\n"
                + "  \"raidTime\": \"" + OffsetDateTime.now().plusMinutes(30) + "\"\n"
                + "}";
    }
}
