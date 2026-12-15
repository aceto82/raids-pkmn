package com.raids.pkmn.niveles.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.raids.pkmn.niveles.response.NivelResponse;
import com.raids.pkmn.niveles.service.NivelesService;

/**
 * API REST de consulta de niveles de incursión.
 */
@RestController
@RequestMapping("/api/v1/niveles")
public class NivelesController {

    private final NivelesService nivelesService;

    public NivelesController(NivelesService nivelesService) {
        this.nivelesService = nivelesService;
    }

    /**
     * Lista los niveles de incursión disponibles.
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<NivelResponse> listNiveles() {
        return nivelesService.getNiveles().stream().map(NivelResponse::from).toList();
    }
}
