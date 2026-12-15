package com.raids.pkmn.gym.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
     * Gimnasios paginados, con filtrado opcional por ciudad (coincidencia exacta).
     */
    public Page<Gym> search(String city, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        if (city != null) {
            return gymRepository.findByCity(city, pageable);
        }
        return gymRepository.findAll(pageable);
    }

    /**
     * Gimnasio por su UUID; lanza {@link GymNotFoundException} si no existe.
     */
    public Gym getGym(UUID id) {
        return gymRepository.findById(id)
                .orElseThrow(() -> new GymNotFoundException(id));
    }
}