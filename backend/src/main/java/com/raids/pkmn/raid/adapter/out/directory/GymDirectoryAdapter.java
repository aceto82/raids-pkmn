package com.raids.pkmn.raid.adapter.out.directory;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.raids.pkmn.gym.application.GymReadService;
import com.raids.pkmn.raid.application.port.out.GymDirectory;
import com.raids.pkmn.raid.application.port.out.GymView;

/**
 * Adapter de {@link GymDirectory} sobre la aplicación del feature {@code gym}.
 * Única clase del feature {@code raid} que conoce {@code gym}: concentra el
 * acoplamiento hacia {@code gym}, delega en {@link GymReadService} (nunca en
 * el repositorio JPA) y traduce la {@code GymView} de {@code gym} a la
 * {@link GymView} propia de {@code raid}.
 */
@Component
public class GymDirectoryAdapter implements GymDirectory {

    private final GymReadService gymReadService;

    public GymDirectoryAdapter(GymReadService gymReadService) {
        this.gymReadService = gymReadService;
    }

    @Override
    public boolean exists(UUID gymId) {
        return gymReadService.exists(gymId);
    }

    @Override
    public Optional<GymView> findById(UUID gymId) {
        return gymReadService.findById(gymId).map(GymDirectoryAdapter::toView);
    }

    @Override
    public List<UUID> findIdsByCity(String city) {
        return gymReadService.findIdsByCity(city);
    }

    @Override
    public List<UUID> findIdsWithinRadius(double lat, double lng, int radiusKm) {
        return gymReadService.findIdsWithinRadius(lat, lng, radiusKm);
    }

    @Override
    public Map<UUID, GymView> findAllByIds(Collection<UUID> gymIds) {
        return gymReadService.findAllByIds(gymIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> toView(entry.getValue())));
    }

    private static GymView toView(com.raids.pkmn.gym.application.GymView gym) {
        return new GymView(gym.id(), gym.name(), gym.address(), gym.city(),
                gym.coordinates().latitude(), gym.coordinates().longitude());
    }
}
