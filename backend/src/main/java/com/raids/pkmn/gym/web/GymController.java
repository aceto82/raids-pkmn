package com.raids.pkmn.gym.web;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.raids.pkmn.gym.exception.GymNotFoundException;
import com.raids.pkmn.gym.model.GymInfoRecord;
import com.raids.pkmn.gym.repository.GymRepository;
import com.raids.pkmn.gym.response.GymPageResponse;
import com.raids.pkmn.gym.response.GymResponse;

/**
 * API REST de consulta de gimnasios de Pokémon GO.
 */
@RestController
@RequestMapping("/api/v1/gyms")
public record GymController(GymRepository gymRepository) {

    private static final int DEFAULT_PAGE_SIZE = 20;

    /**
     * Lista gimnasios con paginación y filtrado opcional por ciudad y nivel de raid.
     */
    @GetMapping
    public GymPageResponse listGyms(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "level", required = false) Integer level,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<GymInfoRecord> result;
        if (city != null && level != null) {
            result = gymRepository.findAllByCityAndLevel(city, level, pageable);
        } else if (city != null) {
            result = gymRepository.findAllByCity(city, pageable);
        } else if (level != null) {
            result = gymRepository.findAllByRaidLevel(level, pageable);
        } else {
            result = gymRepository.findAll(pageable);
        }
        return GymPageResponse.from(result);
    }

    /**
     * Devuelve el detalle de un gimnasio por su ID.
     */
    @GetMapping("/{id}")
    public GymResponse getGym(@PathVariable Long id) {
        return gymRepository.findById(id)
                .map(GymResponse::from)
                .orElseThrow(() -> new GymNotFoundException(id));
    }
}
