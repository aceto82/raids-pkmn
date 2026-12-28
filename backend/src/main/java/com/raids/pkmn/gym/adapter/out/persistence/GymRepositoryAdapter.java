package com.raids.pkmn.gym.adapter.out.persistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.raids.pkmn.gym.application.port.out.GymRepository;
import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.GymStatus;
import com.raids.pkmn.shared.pagination.Page;

/**
 * Adapter de {@link GymRepository} sobre el repositorio Spring Data
 * {@link GymJpaRepository}: única clase del feature que conoce Spring Data
 * para gimnasios. Dueño del dispatch de filtros y del {@link Specification}
 * de búsqueda (ciudad exacta + texto case-insensitive sobre nombre y
 * dirección, combinables), y traduce la paginación de Spring Data a
 * {@link Page}.
 */
@Component
public class GymRepositoryAdapter implements GymRepository {

    /**
     * Carácter de escape usado en los {@code LIKE} de búsqueda: los
     * comodines {@code %} y {@code _} del término buscado se tratan como
     * caracteres literales.
     */
    private static final char LIKE_ESCAPE = '\\';

    private final GymJpaRepository gymJpaRepository;
    private final JdbcTemplate jdbcTemplate;

    public GymRepositoryAdapter(GymJpaRepository gymJpaRepository, JdbcTemplate jdbcTemplate) {
        this.gymJpaRepository = gymJpaRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Page<Gym> search(String city, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        boolean hasCity = city != null && !city.isBlank();
        boolean hasSearch = search != null && !search.isBlank();
        if (hasSearch) {
            return toPage(gymJpaRepository.findAll(specification(city, search), pageable));
        }
        if (hasCity) {
            return toPage(gymJpaRepository.findByCityAndStatus(city, GymStatus.ACTIVO, pageable));
        }
        return toPage(gymJpaRepository.findByStatus(GymStatus.ACTIVO, pageable));
    }

    @Override
    public Optional<Gym> findById(UUID id) {
        return gymJpaRepository.findByIdAndStatus(id, GymStatus.ACTIVO);
    }

    @Override
    public Map<UUID, Gym> findAllByIds(Collection<UUID> ids) {
        return gymJpaRepository.findAllById(ids).stream()
                .filter(gym -> gym.getStatus() == GymStatus.ACTIVO)
                .collect(Collectors.toMap(Gym::getId, gym -> gym));
    }

    @Override
    public boolean exists(UUID id) {
        return gymJpaRepository.existsByIdAndStatus(id, GymStatus.ACTIVO);
    }

    @Override
    public List<String> findCities() {
        return gymJpaRepository.findCities(GymStatus.ACTIVO);
    }

    @Override
    public List<UUID> findIdsByCity(String city) {
        return gymJpaRepository.findIdsByCity(city, GymStatus.ACTIVO);
    }

    @Override
    public Page<Gym> searchNearby(double lat, double lng, int radiusKm, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        boolean hasSearch = search != null && !search.isBlank();
        org.springframework.data.domain.Page<Gym> result = hasSearch
                ? gymJpaRepository.searchNearbyWithSearch(lat, lng, radiusKm,
                        likePattern(search), GymStatus.ACTIVO, pageable)
                : gymJpaRepository.searchNearby(lat, lng, radiusKm, GymStatus.ACTIVO, pageable);
        return toPage(result);
    }

    @Override
    public List<UUID> findIdsWithinRadius(double lat, double lng, int radiusKm) {
        return gymJpaRepository.findIdsWithinRadius(lat, lng, radiusKm, GymStatus.ACTIVO);
    }

    @Override
    public Page<Gym> searchMyGyms(String createdBy, String city, String search, int page, int size) {
        // Orden explícito por createdAt descendente y desempate por id: sin él la
        // paginación de Spring Data no es estable entre peticiones.
        Pageable pageable = PageRequest.of(page, size,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "createdAt")
                        .and(org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.ASC, "id")));
        return toPage(gymJpaRepository.findAll(mySpecification(createdBy, city, search), pageable));
    }

    @Override
    public Optional<Gym> findByIdForAdmin(UUID id) {
        return gymJpaRepository.findById(id);
    }

    @Override
    public List<Gym> findAllByStatus(GymStatus status) {
        return gymJpaRepository.findAllByStatus(status);
    }

    @Override
    public Page<Gym> searchAdmin(GymStatus status, String city, String search, int page, int size) {
        // Orden explícito por createdAt descendente y desempate por id: sin él la
        // paginación de Spring Data no es estable entre peticiones (design D2).
        Pageable pageable = PageRequest.of(page, size,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "createdAt")
                        .and(org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.ASC, "id")));
        return toPage(gymJpaRepository.findAll(adminSpecification(status, city, search), pageable));
    }

    @Override
    public List<String> findAllCities() {
        return gymJpaRepository.findAllCities();
    }

    @Override
    public List<String> findCitiesByCreatedBy(String createdBy) {
        return gymJpaRepository.findCitiesByCreatedBy(createdBy);
    }

    @Override
    public Gym save(Gym gym) {
        return gymJpaRepository.save(gym);
    }

    @Override
    public void lockCreationLimitForUser(String createdBy) {
        // Advisory lock transaccional de PostgreSQL (namespace 2 = gimnasios;
        // no interfiere con el de raids): se ejecuta con JdbcTemplate porque
        // Hibernate rechaza un SELECT nativo bajo @Modifying (design de
        // harden-creation-limits-concurrency). query() y no update(): pgjdbc
        // rechaza executeUpdate() sobre SELECT.
        jdbcTemplate.query("SELECT pg_advisory_xact_lock(2, hashtext(?))",
                (org.springframework.jdbc.core.RowCallbackHandler) resultSet -> {
                }, createdBy);
    }

    @Override
    public long countByCreatedByAndCreatedAtBetween(String createdBy,
                                                    java.time.OffsetDateTime from,
                                                    java.time.OffsetDateTime to) {
        return gymJpaRepository.countByCreatedByAndCreatedAtBetween(createdBy, from, to);
    }

    /**
     * Especificación de la vista de administración: predicados opcionales
     * combinables mediante AND — estado (nulo = todos), ciudad exacta y
     * búsqueda de texto sobre nombre o dirección. Reutiliza {@link #likePattern}
     * para escapar los comodines del término buscado.
     */
    private Specification<Gym> adminSpecification(GymStatus status, String city, String search) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(root.get("city"), city));
            }
            if (search != null && !search.isBlank()) {
                String pattern = likePattern(search);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE),
                        cb.like(cb.lower(root.get("address")), pattern, LIKE_ESCAPE)));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * Especificación del listado propio: predicado obligatorio de dueño
     * ({@code createdBy}) más los predicados opcionales combinables mediante
     * AND — ciudad exacta y búsqueda de texto sobre nombre o dirección.
     * Reutiliza {@link #likePattern} para escapar los comodines del término
     * buscado.
     */
    private Specification<Gym> mySpecification(String createdBy, String city, String search) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("createdBy"), createdBy));
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(root.get("city"), city));
            }
            if (search != null && !search.isBlank()) {
                String pattern = likePattern(search);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE),
                        cb.like(cb.lower(root.get("address")), pattern, LIKE_ESCAPE)));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * Especificación combinada: ciudad exacta y búsqueda de texto por nombre o dirección.
     */
    private Specification<Gym> specification(String city, String search) {
        return (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), GymStatus.ACTIVO));
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(root.get("city"), city));
            }
            if (search != null && !search.isBlank()) {
                String pattern = likePattern(search);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE),
                        cb.like(cb.lower(root.get("address")), pattern, LIKE_ESCAPE)));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    /**
     * Patrón {@code LIKE} para un término de búsqueda: convierte en
     * literales los comodines {@code %}, {@code _} y la propia barra
     * invertida, y lo envuelve en comodines para la búsqueda por contención.
     * El escape de la barra invertida se hace primero para no doble-escapar
     * los que introducen los comodines.
     */
    private static String likePattern(String search) {
        String escaped = search
                .toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static Page<Gym> toPage(org.springframework.data.domain.Page<Gym> result) {
        return Page.of(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
}
