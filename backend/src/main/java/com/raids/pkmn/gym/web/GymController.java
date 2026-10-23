package com.raids.pkmn.gym.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.raids.pkmn.gym.response.GymPageResponse;
import com.raids.pkmn.gym.response.GymResponse;
import com.raids.pkmn.gym.service.GymService;

/**
 * API REST de consulta de gimnasios de Pokémon GO.
 */
@RestController
@RequestMapping("/api/v1/gyms")
public final class GymController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final GymService gymService;

    public GymController(GymService gymService) {
        this.gymService = gymService;
    }

    /**
     * Lista gimnasios con paginación y filtrado opcional por ciudad y nivel de raid.
     */
    @PreAuthorize("isAuthenticated()")
@GetMapping
    public GymPageResponse listGyms(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "level", required = false) Integer level,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {

        return GymPageResponse.from(gymService.search(city, level, page, size));
    }

    /**
     * Devuelve el detalle de un gimnasio por su ID.
     */
    @PreAuthorize("isAuthenticated()")
@GetMapping("/{id}")
    public GymResponse getGym(@PathVariable Long id) {
        return GymResponse.from(gymService.getGym(id));
    }
}
