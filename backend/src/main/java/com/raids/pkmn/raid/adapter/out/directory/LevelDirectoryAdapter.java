package com.raids.pkmn.raid.adapter.out.directory;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.raids.pkmn.level.application.LevelReadService;
import com.raids.pkmn.raid.application.port.out.LevelDirectory;

/**
 * Adapter de {@link LevelDirectory} sobre la aplicación del catálogo de
 * niveles (change align-level-directory-with-read-service). Única clase del
 * feature {@code raid} que conoce {@code level}: concentra el acoplamiento
 * hacia {@code level}, delega en {@link LevelReadService} (nunca en el
 * repositorio JPA ni en la entidad {@code Level}) y traduce la {@link LevelView}
 * de {@code level} a la {@link com.raids.pkmn.raid.application.port.out.LevelView}
 * propia de {@code raid}. Solo resuelve niveles con estado activo.
 */
@Component
public class LevelDirectoryAdapter implements LevelDirectory {

    private final LevelReadService levelReadService;

    public LevelDirectoryAdapter(LevelReadService levelReadService) {
        this.levelReadService = levelReadService;
    }

    @Override
    public boolean exists(UUID levelId) {
        return levelReadService.exists(levelId);
    }

    @Override
    public Optional<com.raids.pkmn.raid.application.port.out.LevelView> findById(UUID levelId) {
        return levelReadService.findById(levelId).map(LevelDirectoryAdapter::toView);
    }

    @Override
    public Map<UUID, com.raids.pkmn.raid.application.port.out.LevelView> findAllByIds(
            Collection<UUID> levelIds) {
        return levelReadService.findAllByIds(levelIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> toView(entry.getValue())));
    }


    /**
     * Traduce la view del catálogo ({@code level}) a la view del puerto
     * ({@code raid}) campo a campo.
     */
    private static com.raids.pkmn.raid.application.port.out.LevelView toView(
            com.raids.pkmn.level.application.LevelView level) {
        return new com.raids.pkmn.raid.application.port.out.LevelView(
                level.id(), level.description(), level.icon(), level.status());
    }
}
