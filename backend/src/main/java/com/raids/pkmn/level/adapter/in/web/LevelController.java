package com.raids.pkmn.level.adapter.in.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.raids.pkmn.level.application.LevelReadService;

/**
 * API REST de consulta de niveles de incursión.
 */
@RestController
@RequestMapping("/api/v1/levels")
public class LevelController {

    private final LevelReadService levelReadService;

    public LevelController(LevelReadService levelReadService) {
        this.levelReadService = levelReadService;
    }

    /**
     * Lista los niveles de incursión disponibles.
     */
    @GetMapping
    public List<LevelResponse> listLevels() {
        return levelReadService.getLevels().stream().map(LevelResponseAssembler::toResponse).toList();
    }
}