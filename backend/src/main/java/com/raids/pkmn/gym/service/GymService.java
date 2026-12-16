package com.raids.pkmn.gym.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.raids.pkmn.gym.entity.Gym;
import com.raids.pkmn.gym.exception.GymNotFoundException;
import com.raids.pkmn.gym.repository.GymJpaRepository;

/**
 * Lógica de uso de gimnasios: búsqueda paginada por ciudad y detalle por UUID
 * sobre la base de datos PostgreSQL (change migrate-gyms-to-postgres).
 */
@Service
public class GymService {

    private final GymJpaRepository gymRepository;

    public GymService(GymJpaRepository gymRepository) {
        this.gymRepository = gymRepository;
    }

    /**
     * Gimnasios paginados, con filtrado opcional por ciudad (coincidencia exacta)
     * y búsqueda opcional de texto sobre nombre y dirección (case-insensitive).
     * Ambos filtros son combinables (change paginate-gyms-list).
     */
    public Page<Gym> search(String city, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        boolean hasCity = city != null && !city.isBlank();
        boolean hasSearch = search != null && !search.isBlank();
        if (hasSearch || (hasCity && search != null)) {
            return gymRepository.findAll(specification(city, search), pageable);
        }
        if (hasCity) {
            return gymRepository.findByCity(city, pageable);
        }
        return gymRepository.findAll(pageable);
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

    /**
     * Gimnasio por su UUID; lanza {@link GymNotFoundException} si no existe.
     */
    public Gym getGym(UUID id) {
        return gymRepository.findById(id)
                .orElseThrow(() -> new GymNotFoundException(id));
    }
}