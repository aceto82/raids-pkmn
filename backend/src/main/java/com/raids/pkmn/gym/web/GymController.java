package com.raids.pkmn.gym.web;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.raids.pkmn.gym.response.GymPageResponse;
import com.raids.pkmn.gym.response.GymResponse;
import com.raids.pkmn.gym.service.GymService;

/**
 * API REST de consulta de gimnasios de Pokémon GO.
 */
@RestController
@RequestMapping("/api/v1/gyms")
public class GymController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final GymService gymService;

    public GymController(GymService gymService) {
        this.gymService = gymService;
    }

    /**
     * Lista gimnasios con paginación, filtrado opcional por ciudad y búsqueda
     * opcional de texto sobre nombre y dirección (change paginate-gyms-list).
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public GymPageResponse listGyms(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {

        return GymPageResponse.from(gymService.search(city, search, page, size));
    }

    /**
     * Devuelve el detalle de un gimnasio por su UUID.
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public GymResponse getGym(@PathVariable UUID id) {
        return GymResponse.from(gymService.getGym(id));
    }
}