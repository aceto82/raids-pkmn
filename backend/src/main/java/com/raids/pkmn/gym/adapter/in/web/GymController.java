package com.raids.pkmn.gym.adapter.in.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Min;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.raids.pkmn.gym.application.GymReadService;
import com.raids.pkmn.shared.web.Pagination;

/**
 * API REST de consulta de gimnasios de Pokémon GO.
 */
@Validated
@RestController
@RequestMapping("/api/v1/gyms")
public class GymController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final GymReadService gymReadService;

    public GymController(GymReadService gymReadService) {
        this.gymReadService = gymReadService;
    }

    /**
     * Lista gimnasios con paginación, filtrado opcional por ciudad y búsqueda
     * opcional de texto sobre nombre y dirección (change paginate-gyms-list).
     * El tamaño de página se recorta a {@link Pagination#MAX_PAGE_SIZE} y los
     * parámetros negativos se rechazan con 400
     * (change harden-pagination-and-exception-handling).
     */
    @GetMapping
    public GymPageResponse listGyms(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(0) int size) {

        return GymResponseAssembler.toPageResponse(
                gymReadService.search(city, search, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
    }

    /**
     * Ciudades distintas presentes en el catálogo de gimnasios, ordenadas
     * alfabéticamente. El segmento literal {@code cities} no colisiona con
     * {@code /{id}}: el id es un UUID tipado y Spring prioriza el literal.
     */
    @GetMapping("/cities")
    public List<String> listCities() {
        return gymReadService.listCities();
    }

    /**
     * Devuelve el detalle de un gimnasio por su UUID.
     */
    @GetMapping("/{id}")
    public GymResponse getGym(@PathVariable UUID id) {
        return GymResponseAssembler.toResponse(gymReadService.getGym(id));
    }
}
