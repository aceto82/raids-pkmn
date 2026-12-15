package com.raids.pkmn.web;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.util.StringUtils;

import com.raids.pkmn.security.ReturnUrlFilter;

/**
 * Controlador de la raíz del backend.
 *
 * La aplicación es frontend-driven: tras completar el login de Keycloak, Spring Security
 * redirige a la raíz del backend. Este controlador redirige al frontend: a la URL indicada
 * en {@code returnUrl} durante el login si existe en la sesión, o al origen del frontend
 * por defecto en caso contrario.
 */
@Controller
public class HomeController {

    private final String defaultFrontendOrigin;

    public HomeController(@Value("${app.security.allowed-origins}") String allowedOrigins) {
        this.defaultFrontendOrigin = parseOrigins(allowedOrigins).orElse("http://localhost:4200");
    }

    /**
     * Redirige al frontend. Si la sesión guarda una URL de retorno válida (la indicada en
     * {@code returnUrl} durante el login) se redirige ahí; en caso contrario, al origen
     * del frontend por defecto.
     */
    @GetMapping("/")
    public String home(HttpSession session) {
        String returnUrl = (String) session.getAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE);
        if (returnUrl != null) {
            session.removeAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE);
            return "redirect:" + returnUrl;
        }
        return "redirect:" + defaultFrontendOrigin;
    }

    private Optional<String> parseOrigins(String allowedOrigins) {
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
        return origins.stream().findFirst();
    }
}
