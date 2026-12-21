package com.raids.pkmn.level.application;

import java.util.List;

import org.springframework.stereotype.Service;

import com.raids.pkmn.level.application.port.out.LevelRepository;
import com.raids.pkmn.level.domain.Level;

/**
 * Caso de uso de lectura de niveles de incursión: consulta del catálogo activo.
 * El catálogo es solo de lectura (sembrado por Flyway), por lo que no hay
 * servicio de escritura ni comandos. Traduce el dominio a views de aplicación;
 * no conoce tipos de Spring Data, JPA ni web.
 */
@Service
public class LevelReadService {

    private final LevelRepository levelRepository;

    public LevelReadService(LevelRepository levelRepository) {
        this.levelRepository = levelRepository;
    }

    /** Niveles de incursión con estado activo, en el orden del catálogo. */
    public List<LevelView> getLevels() {
        return levelRepository.findActiveLevels().stream().map(LevelReadService::toView).toList();
    }

    private static LevelView toView(Level level) {
        return new LevelView(level.getId(), level.getDescription(), level.getIcon(), level.getStatus());
    }
}
