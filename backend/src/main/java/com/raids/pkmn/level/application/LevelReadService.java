package com.raids.pkmn.level.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.raids.pkmn.level.application.port.out.LevelRepository;
import com.raids.pkmn.level.domain.Level;

/**
 * Caso de uso de lectura de niveles de incursión: consulta del catálogo activo
 * y resolución puntual de niveles por identificador para los directorios de
 * otras features. El catálogo es solo de lectura (sembrado por Flyway), por lo
 * que no hay servicio de escritura ni comandos. Traduce el dominio a views de
 * aplicación; no conoce tipos de Spring Data, JPA ni web.
 *
 * Toda consulta devuelve únicamente niveles con estado activo: un nivel
 * inactivo es indistinguible de uno inexistente.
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

    /**
     * Indica si existe un nivel activo con el identificador dado. Los niveles
     * inactivos se tratan como inexistentes.
     */
    public boolean exists(UUID id) {
        return levelRepository.exists(id);
    }

    /**
     * View del nivel activo con el identificador dado, si existe. Los niveles
     * inactivos se tratan como inexistentes.
     */
    public Optional<LevelView> findById(UUID id) {
        return levelRepository.findById(id).map(LevelReadService::toView);
    }

    /**
     * Views de los niveles activos con los identificadores dados, indexadas por
     * su id. Los ids inexistentes o inactivos no aparecen en el mapa.
     */
    public Map<UUID, LevelView> findAllByIds(Collection<UUID> ids) {
        return levelRepository.findActiveByIds(ids).stream()
                .collect(Collectors.toMap(Level::getId, LevelReadService::toView));
    }

    private static LevelView toView(Level level) {
        return new LevelView(level.getId(), level.getDescription(), level.getIcon(), level.getStatus());
    }
}
