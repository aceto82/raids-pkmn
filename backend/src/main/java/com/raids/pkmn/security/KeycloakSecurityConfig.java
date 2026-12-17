package com.raids.pkmn.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler;
import org.springframework.security.web.authentication.DelegatingAuthenticationEntryPoint;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcherEntry;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Configuración de seguridad: login OAuth 2.0 / OpenID Connect contra Keycloak,
 * sesión de servidor y CORS con credenciales para el frontend Angular.
 *
 * <p><b>Decisión sobre CSRF</b> (change harden-session-cookie-and-document-csrf,
 * hallazgo B5 del informe de revisión): CSRF se desactiva en {@code /api/**} porque
 * la API la consume una SPA Angular autenticada por cookie de sesión. Las premisas
 * que lo hacen aceptable:
 * <ul>
 *   <li>{@code POST /api/v1/raids} exige cuerpo JSON: un formulario cross-origin no
 *       puede fijar {@code application/json} (request simple → 415/400) y un fetch
 *       con JSON fuerza preflight, bloqueado por la whitelist CORS.</li>
 *   <li>Los endpoints DELETE son inalcanzables por formularios (HTML no soporta
 *       DELETE y {@code HiddenHttpMethodFilter} está deshabilitado) y por fetch
 *       DELETE (preflight).</li>
 *   <li>La superficie restante es {@code POST /api/v1/raids/{id}/confirm} (sin body):
 *       alcanzable por un formulario cross-origin simple solo si el navegador envía
 *       la cookie cross-site —lo que contradice el default Lax de los navegadores
 *       modernos— y el atacante conoce el UUID de una raid activa; el impacto es
 *       menor (la víctima queda "confirmada").</li>
 *   <li>La cookie de sesión se emite con {@code SameSite=Lax} y {@code HttpOnly}
 *       explícitos ({@code server.servlet.session.cookie.*}): la app asume un
 *       despliegue same-site (frontend y API en el mismo registrable domain); los
 *       XHR cross-site no llevan la cookie.</li>
 * </ul>
 *
 * <p><b>Disparador para revisitar la decisión:</b> un despliegue cross-site
 * (frontend y API en registrable domains distintos) o una escalada del modelo de
 * amenaza. En ese caso {@code SameSite=None} + tokens CSRF
 * ({@code CookieCsrfTokenRepository} + interceptor custom en Angular, dado que el
 * XSRF integrado sólo aplica a requests same-origin), o Bearer tokens, pasan a ser
 * requisito.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class KeycloakSecurityConfig {

    private static final String API_PATTERN = "/api/**";
    private static final String LOGOUT_PATH = "/logout";
    private static final String LOGIN_PATH = "/oauth2/authorization/keycloak";
    private static final String CALLBACK_PATH = "/oauth2/callback";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           CorsConfigurationSource corsConfigurationSource,
                                           LogoutSuccessHandler keycloakLogoutSuccessHandler) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.ignoringRequestMatchers(PathPatternRequestMatcher.pathPattern(API_PATTERN)))
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .redirectionEndpoint(redirection -> redirection.baseUri(CALLBACK_PATH))
                        .failureHandler(new AuthenticationEntryPointFailureHandler(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        new DelegatingAuthenticationEntryPoint(
                                new LoginUrlAuthenticationEntryPoint(LOGIN_PATH),
                                List.of(new RequestMatcherEntry<>(
                                        PathPatternRequestMatcher.pathPattern(API_PATTERN),
                                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))))))
                .logout(logout -> logout
                        .logoutRequestMatcher(new OrRequestMatcher(
                                PathPatternRequestMatcher.pathPattern(HttpMethod.GET, LOGOUT_PATH),
                                PathPatternRequestMatcher.pathPattern(HttpMethod.POST, LOGOUT_PATH)))
                        .logoutSuccessHandler(keycloakLogoutSuccessHandler)
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.security.allowed-origins}") String allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * Tras invalidar la sesión local, redirige al endpoint de logout de Keycloak para
     * cerrar también la sesión del proveedor (single sign-out).
     *
     * Envía {@code id_token_hint} (el ID token del usuario) para que Keycloak cierre la
     * sesión SSO sin mostrar una página de confirmación, y {@code post_logout_redirect_uri}
     * para devolver al usuario al frontend tras el logout (la URI debe estar registrada en
     * "Valid post logout redirect URIs" del client de Keycloak).
     */
    @Bean
    public LogoutSuccessHandler keycloakLogoutSuccessHandler(
            @Value("${spring.security.oauth2.client.provider.keycloak.logout-uri:}") String logoutUri,
            @Value("${spring.security.oauth2.client.registration.keycloak.client-id}") String clientId,
            @Value("${app.security.frontend-origin:http://localhost:4200}") String frontendOrigin) {
        return (request, response, authentication) -> {
            if (!StringUtils.hasText(logoutUri)) {
                response.sendRedirect("/");
                return;
            }
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(logoutUri)
                    .queryParam("client_id", clientId)
                    .queryParam("post_logout_redirect_uri", frontendOrigin);
            if (authentication != null && authentication.getPrincipal() instanceof OidcUser oidcUser) {
                builder.queryParam("id_token_hint", oidcUser.getIdToken().getTokenValue());
            }
            response.sendRedirect(builder.build().toUriString());
        };
    }
}
