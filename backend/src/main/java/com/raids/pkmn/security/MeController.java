package com.raids.pkmn.security;

import java.security.Principal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Identidad y roles de la sesión autenticada: la SPA no puede leer los
 * claims del ID token (autenticación por cookie de sesión), así que este
 * endpoint es el canal para distinguir administradores de usuarios comunes.
 */
@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    @GetMapping
    public MeResponse me(Principal principal, org.springframework.security.core.Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .sorted()
                .toList();
        return new MeResponse(principal.getName(), roles);
    }

    public record MeResponse(String username, List<String> roles) {
    }
}
