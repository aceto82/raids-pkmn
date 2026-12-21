package com.raids.pkmn.raid.adapter.out.directory;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.raids.pkmn.gym.entity.Gym;
import com.raids.pkmn.gym.repository.GymJpaRepository;
import com.raids.pkmn.raid.application.port.out.GymDirectory;
import com.raids.pkmn.raid.application.port.out.GymView;

/**
 * Adapter de {@link GymDirectory} sobre el repositorio Spring Data del feature
 * {@code gym} (change decouple-raid-service). Única clase del feature {@code raid}
 * que conoce el repositorio JPA de gimnasios y la entidad {@code Gym}: concentra el
 * acoplamiento hacia {@code gym} y mapea entidad → {@link GymView} sin lógica
 * adicional.
 */
@Component
public class GymDirectoryAdapter implements GymDirectory {

    private final GymJpaRepository gymRepository;

    public GymDirectoryAdapter(GymJpaRepository gymRepository) {
        this.gymRepository = gymRepository;
    }

    @Override
    public boolean exists(UUID gymId) {
        return gymRepository.existsById(gymId);
    }

    @Override
    public Optional<GymView> findById(UUID gymId) {
        return gymRepository.findById(gymId).map(GymDirectoryAdapter::toView);
    }

    @Override
    public Map<UUID, GymView> findAllByIds(Collection<UUID> gymIds) {
        return gymRepository.findAllById(gymIds).stream()
                .collect(Collectors.toMap(Gym::getId, GymDirectoryAdapter::toView));
    }

    private static GymView toView(Gym gym) {
        return new GymView(gym.getId(), gym.getName(), gym.getAddress(), gym.getCity(),
                gym.getLatitude(), gym.getLongitude());
    }
}
