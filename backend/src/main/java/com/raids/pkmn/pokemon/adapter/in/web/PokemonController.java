package com.raids.pkmn.pokemon.adapter.in.web;

import jakarta.validation.constraints.Min;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.raids.pkmn.pokemon.application.PokemonReadService;
import com.raids.pkmn.shared.web.Pagination;

/**
 * API REST de consulta de Pokémon.
 */
@Validated
@RestController
@RequestMapping("/api/v1/pokemons")
public class PokemonController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final PokemonReadService pokemonReadService;

    public PokemonController(PokemonReadService pokemonReadService) {
        this.pokemonReadService = pokemonReadService;
    }

    /**
     * Lista Pokémon con paginación y filtrado opcional por nombre. El tamaño de
     * página se recorta a {@link Pagination#MAX_PAGE_SIZE} y los parámetros
     * inválidos (página negativa o tamaño menor que 1) se rechazan con 400
     * (change harden-pagination-and-exception-handling,
     * reject-zero-page-size).
     */
    @GetMapping
    public PokemonPageResponse listPokemons(
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(1) int size) {

        return PokemonResponseAssembler.toPageResponse(
                pokemonReadService.search(search, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
    }

    /**
     * Devuelve el detalle de un Pokémon por su ID.
     */
    @GetMapping("/{id}")
    public PokemonResponse getPokemon(@PathVariable Long id) {
        return PokemonResponseAssembler.toResponse(pokemonReadService.getPokemon(id));
    }
}
