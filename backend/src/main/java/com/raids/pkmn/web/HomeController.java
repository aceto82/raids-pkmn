package com.raids.pkmn.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import com.raids.pkmn.security.ReturnUrlFilter;
import com.raids.pkmn.security.SecurityProperties;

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

    public HomeController(SecurityProperties securityProperties) {
        this.defaultFrontendOrigin = securityProperties.resolvedFrontendOrigin();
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
}
