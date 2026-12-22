package com.raids.pkmn.raid.adapter.out.directory;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.raids.pkmn.level.adapter.out.persistence.LevelJpaRepository;
import com.raids.pkmn.level.domain.Level;
import com.raids.pkmn.raid.application.port.out.LevelDirectory;
import com.raids.pkmn.raid.application.port.out.LevelView;

/**
 * Adapter de {@link LevelDirectory} sobre el repositorio Spring Data del feature
 * {@code level} (change decouple-raid-service). Única clase del feature {@code raid}
 * que conoce el repositorio JPA de niveles y la entidad {@code Level}: concentra el
 * acoplamiento hacia {@code level} y mapea entidad → {@link LevelView} sin lógica
 * adicional.
 */
@Component
public class LevelDirectoryAdapter implements LevelDirectory {

    private final LevelJpaRepository levelRepository;

    public LevelDirectoryAdapter(LevelJpaRepository levelRepository) {
        this.levelRepository = levelRepository;
    }

    @Override
    public boolean exists(UUID levelId) {
        return levelRepository.existsById(levelId);
    }

    @Override
    public Optional<LevelView> findById(UUID levelId) {
        return levelRepository.findById(levelId).map(LevelDirectoryAdapter::toView);
    }

    @Override
    public Map<UUID, LevelView> findAllByIds(Collection<UUID> levelIds) {
        return levelRepository.findAllById(levelIds).stream()
                .collect(Collectors.toMap(Level::getId, LevelDirectoryAdapter::toView));
    }

    private static LevelView toView(Level level) {
        return new LevelView(level.getId(), level.getDescription(), level.getIcon(), level.getStatus());
    }
}
