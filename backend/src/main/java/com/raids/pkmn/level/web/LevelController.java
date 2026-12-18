package com.raids.pkmn.level.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.raids.pkmn.level.response.LevelResponse;
import com.raids.pkmn.level.service.LevelService;

/**
 * API REST de consulta de niveles de incursión.
 */
@RestController
@RequestMapping("/api/v1/levels")
public class LevelController {

    private final LevelService levelService;

    public LevelController(LevelService levelService) {
        this.levelService = levelService;
    }

    /**
     * Lista los niveles de incursión disponibles.
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<LevelResponse> listLevels() {
        return levelService.getLevels().stream().map(LevelResponse::from).toList();
    }
}