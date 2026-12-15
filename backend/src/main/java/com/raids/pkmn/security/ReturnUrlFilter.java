package com.raids.pkmn.security;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Captura el parámetro {@code returnUrl} de la URL de login y lo guarda en la sesión.
 *
 * Spring Security no redirige a la URL indicada en {@code returnUrl} tras completar el
 * login: redirige siempre a la raíz del backend. Este filtro guarda la URL en la
 * sesión para que el {@link com.raids.pkmn.web.HomeController} pueda redirigir al
 * frontend después de la autenticación.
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

    public ReturnUrlFilter(@Value("${app.security.allowed-origins}") String allowedOrigins) {
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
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
