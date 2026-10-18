package com.raids.pkmn.gym.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.raids.pkmn.gym.exception.GymNotFoundException;
import com.raids.pkmn.gym.model.GymInfoRecord;
import com.raids.pkmn.gym.repository.GymRepository;

/**
 * Lógica de uso de gimnasios: paginación, filtrado opcional por ciudad y nivel de raid,
 * y consulta de detalle por ID.
 */
@Service
public class GymService {

    private final GymRepository gymRepository;

    public GymService(GymRepository gymRepository) {
        this.gymRepository = gymRepository;
    }

    /**
     * Busca gimnasios paginados aplicando los filtros opcionales de ciudad y nivel de raid.
     */
    public Page<GymInfoRecord> search(String city, Integer level, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        if (city != null && level != null) {
            return gymRepository.findAllByCityAndLevel(city, level, pageable);
        }
        if (city != null) {
            return gymRepository.findAllByCity(city, pageable);
        }
        if (level != null) {
            return gymRepository.findAllByRaidLevel(level, pageable);
        }
        return gymRepository.findAll(pageable);
    }

    /**
     * Devuelve el detalle de un gimnasio por su ID.
     *
     * @throws GymNotFoundException si no existe un gimnasio con ese ID.
     */
    public GymInfoRecord getGym(Long id) {
        return gymRepository.findById(id)
                .orElseThrow(() -> new GymNotFoundException(id));
    }
}
