package com.raids.pkmn.gym.adapter.out.persistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import com.raids.pkmn.gym.application.GymPage;
import com.raids.pkmn.gym.application.port.out.GymRepository;
import com.raids.pkmn.gym.domain.Gym;

/**
 * Adapter de {@link GymRepository} sobre el repositorio Spring Data
 * {@link GymJpaRepository}: única clase del feature que conoce Spring Data
 * para gimnasios. Dueño del dispatch de filtros y del {@link Specification}
 * de búsqueda (ciudad exacta + texto case-insensitive sobre nombre y
 * dirección, combinables), y traduce la paginación de Spring Data a
 * {@link GymPage}.
 */
@Component
public class GymRepositoryAdapter implements GymRepository {

    private final GymJpaRepository gymJpaRepository;

    public GymRepositoryAdapter(GymJpaRepository gymJpaRepository) {
        this.gymJpaRepository = gymJpaRepository;
    }

    @Override
    public GymPage<Gym> search(String city, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        boolean hasCity = city != null && !city.isBlank();
        boolean hasSearch = search != null && !search.isBlank();
        if (hasSearch) {
            return toPage(gymJpaRepository.findAll(specification(city, search), pageable));
        }
        if (hasCity) {
            return toPage(gymJpaRepository.findByCity(city, pageable));
        }
        return toPage(gymJpaRepository.findAll(pageable));
    }

    @Override
    public Optional<Gym> findById(UUID id) {
        return gymJpaRepository.findById(id);
    }

    @Override
    public Map<UUID, Gym> findAllByIds(Collection<UUID> ids) {
        return gymJpaRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Gym::getId, gym -> gym));
    }

    @Override
    public boolean exists(UUID id) {
        return gymJpaRepository.existsById(id);
    }

    @Override
    public List<String> findCities() {
        return gymJpaRepository.findCities();
    }

    @Override
    public List<UUID> findIdsByCity(String city) {
        return gymJpaRepository.findIdsByCity(city);
    }

    @Override
    public GymPage<Gym> searchNearby(double lat, double lng, int radiusKm, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        boolean hasSearch = search != null && !search.isBlank();
        Page<Gym> result = hasSearch
                ? gymJpaRepository.searchNearbyWithSearch(lat, lng, radiusKm,
                        "%" + search.toLowerCase() + "%", pageable)
                : gymJpaRepository.searchNearby(lat, lng, radiusKm, pageable);
        return toPage(result);
    }

    @Override
    public List<UUID> findIdsWithinRadius(double lat, double lng, int radiusKm) {
        return gymJpaRepository.findIdsWithinRadius(lat, lng, radiusKm);
    }

    /**
     * Especificación combinada: ciudad exacta y búsqueda de texto por nombre o dirección.
     */
    private Specification<Gym> specification(String city, String search) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(root.get("city"), city));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("address")), pattern)));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    private static GymPage<Gym> toPage(Page<Gym> result) {
        return new GymPage<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
}
