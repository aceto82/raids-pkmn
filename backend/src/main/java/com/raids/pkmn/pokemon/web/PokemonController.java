package com.raids.pkmn.pokemon.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.raids.pkmn.pokemon.response.PokemonPageResponse;
import com.raids.pkmn.pokemon.response.PokemonResponse;
import com.raids.pkmn.pokemon.service.PokemonService;

/**
 * API REST de consulta de Pokémon.
 */
@RestController
@RequestMapping("/api/v1/pokemons")
public class PokemonController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final PokemonService pokemonService;

    public PokemonController(PokemonService pokemonService) {
        this.pokemonService = pokemonService;
    }

    /**
     * Lista Pokémon con paginación y filtrado opcional por nombre.
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public PokemonPageResponse listPokemons(
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {

        return PokemonPageResponse.from(pokemonService.search(search, page, size));
    }

    /**
     * Devuelve el detalle de un Pokémon por su ID.
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public PokemonResponse getPokemon(@PathVariable Long id) {
        return PokemonResponse.from(pokemonService.getPokemon(id));
    }
}
