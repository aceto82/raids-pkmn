package com.raids.pkmn.security;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Captura el parámetro {@code returnUrl} de la URL de login y lo guarda en la sesión.
 *
 * Spring Security no redirige a la URL indicada en {@code returnUrl} tras completar el
 * login: el success handler del login OAuth 2.0 está configurado para redirigir siempre
 * a la raíz del backend, ignorando cualquier petición guardada en el RequestCache (ver
 * {@code KeycloakSecurityConfig.oauth2SuccessHandler}, change fix-post-login-redirect).
 * Este filtro guarda la URL en la sesión para que el {@link com.raids.pkmn.web.HomeController}
 * pueda redirigir al frontend después de la autenticación.
 *
 * Solo se guarda si la URL pertenece a uno de los orígenes permitidos, para evitar
 * redirecciones abiertas (open redirect).
 */
@Component
@Order(-200)
public class ReturnUrlFilter extends OncePerRequestFilter {

    public static final String SESSION_ATTRIBUTE = "returnUrl";

    private static final String LOGIN_PATH = "/oauth2/authorization/keycloak";

    private final List<String> allowedOrigins;

    public ReturnUrlFilter(SecurityProperties securityProperties) {
        // Defensa en profundidad (change harden-configuration-properties-validation): el
        // bind de Spring garantiza lista no nula gracias a la validación de
        // SecurityProperties; la construcción directa (p. ej. tests) no pasa por ella.
        List<String> origins = securityProperties.allowedOrigins();
        this.allowedOrigins = origins != null ? origins : List.of();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        if (LOGIN_PATH.equals(request.getRequestURI())) {
            String returnUrl = request.getParameter("returnUrl");
            if (returnUrl != null && allowedOrigins.contains(returnUrl)) {
                request.getSession(true).setAttribute(SESSION_ATTRIBUTE, returnUrl);
            }
        }
        chain.doFilter(request, response);
    }
}
