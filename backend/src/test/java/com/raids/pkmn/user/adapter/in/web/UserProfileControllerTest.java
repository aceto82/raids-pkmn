package com.raids.pkmn.user.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientAutoConfiguration;
import org.springframework.boot.security.oauth2.client.autoconfigure.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import tools.jackson.databind.ObjectMapper;
import com.raids.pkmn.user.application.UpdateUserProfileCommand;
import com.raids.pkmn.user.application.UserProfileService;
import com.raids.pkmn.user.application.UserProfileView;
import com.raids.pkmn.user.domain.Team;
import com.raids.pkmn.user.domain.exception.InvalidUserProfileException;

/**
 * Tests del borde web del perfil (change add-user-profile): la identidad se
 * resuelve del principal OIDC (el {@code sub}), GET devuelve el perfil y
 * PATCH lo actualiza con reemplazo completo; un equipo inválido responde 400
 * sin llegar al servicio.
 */
@WebMvcTest(controllers = UserProfileController.class,
        excludeAutoConfiguration = {OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class})
@AutoConfigureMockMvc
class UserProfileControllerTest {

    private static final String SUBJECT = "a1b2c3d4-0000-0000-0000-000000000001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserProfileService userProfileService;

    @Test
    void getMeDevuelveElPerfilResolviendoElSubDelPrincipal() throws Exception {
        when(userProfileService.getProfile(SUBJECT)).thenReturn(new UserProfileView("Bucaramanga", Team.RED));

        mockMvc.perform(get("/api/v1/users/me").with(user("test-user")).with(oidcPrincipal(SUBJECT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredCity").value("Bucaramanga"))
                .andExpect(jsonPath("$.team").value("red"));

        verify(userProfileService).getProfile(SUBJECT);
    }

    @Test
    void getMeSinRegistroResponde200ConPerfilVacio() throws Exception {
        when(userProfileService.getProfile(SUBJECT)).thenReturn(new UserProfileView(null, null));

        mockMvc.perform(get("/api/v1/users/me").with(user("test-user")).with(oidcPrincipal(SUBJECT)))
                .andExpect(status().isOk());

        verify(userProfileService).getProfile(SUBJECT);
    }

    @Test
    void elPerfilSobreviveACambioDeUsername() throws Exception {
        // La clave del perfil es el sub, no el preferred_username (spec
        // user-profile): dos sesiones con el mismo sub y distinto username
        // resuelven al mismo perfil guardado.
        when(userProfileService.getProfile(SUBJECT)).thenReturn(new UserProfileView("Bucaramanga", Team.RED));

        mockMvc.perform(get("/api/v1/users/me")
                        .with(user("raid-tester-viejo"))
                        .with(oidcPrincipal(SUBJECT, "raid-tester-viejo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredCity").value("Bucaramanga"));

        mockMvc.perform(get("/api/v1/users/me")
                        .with(user("raid-tester-nuevo"))
                        .with(oidcPrincipal(SUBJECT, "raid-tester-nuevo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.team").value("red"));

        verify(userProfileService, times(2)).getProfile(SUBJECT);
    }

    @Test
    void patchMeActualizaElPerfilYResuelveElSubDelPrincipal() throws Exception {
        when(userProfileService.updateProfile(eq(SUBJECT), any()))
                .thenReturn(new UserProfileView("Bucaramanga", Team.BLUE));

        mockMvc.perform(patch("/api/v1/users/me")
                        .with(user("test-user"))
                        .with(oidcPrincipal(SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserProfileUpdateRequest("Bucaramanga", "blue"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredCity").value("Bucaramanga"))
                .andExpect(jsonPath("$.team").value("blue"));

        verify(userProfileService).updateProfile(SUBJECT,
                new UpdateUserProfileCommand("Bucaramanga", Team.BLUE));
    }

    @Test
    void patchMeConEquipoInvalidoResponde400() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me")
                        .with(user("test-user"))
                        .with(oidcPrincipal(SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserProfileUpdateRequest(null, "purple"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchMeConCiudadInvalidaResponde400() throws Exception {
        // La validación de la ciudad vive en el dominio; el servicio mockeado
        // simula su rechazo (InvalidUserProfileException) para verificar el 400.
        when(userProfileService.updateProfile(eq(SUBJECT), any()))
                .thenThrow(new InvalidUserProfileException(
                        "La ciudad de preferencia no puede exceder 100 caracteres"));

        mockMvc.perform(patch("/api/v1/users/me")
                        .with(user("test-user"))
                        .with(oidcPrincipal(SUBJECT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserProfileUpdateRequest("x".repeat(101), null))))
                .andExpect(status().isBadRequest());
    }

    /**
     * Fija el principal de la petición como una sesión OIDC real: un
     * {@link OAuth2AuthenticationToken} cuyo principal es un {@link OidcUser}
     * con el {@code sub} dado. En este slice el postprocessor de seguridad no
     * resuelve el parámetro {@code Authentication} del controller, así que el
     * principal se fija a mano (mismo patrón que el helper {@code principal()}
     * del resto de tests web).
     */
    private static RequestPostProcessor oidcPrincipal(String subject) {
        return oidcPrincipal(subject, "test-user");
    }

    private static RequestPostProcessor oidcPrincipal(String subject, String username) {
        return request -> {
            request.setUserPrincipal(oidcAuthentication(subject, username));
            return request;
        };
    }

    private static OAuth2AuthenticationToken oidcAuthentication(String subject, String username) {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_USER"));
        Map<String, Object> claims = Map.of("sub", subject, "preferred_username", username);
        OidcIdToken idToken = new OidcIdToken("token-value", Instant.now(),
                Instant.now().plusSeconds(3600), claims);
        OidcUser oidcUser = new DefaultOidcUser(authorities, idToken, "preferred_username");
        return new OAuth2AuthenticationToken(oidcUser, authorities, "keycloak");
    }
}