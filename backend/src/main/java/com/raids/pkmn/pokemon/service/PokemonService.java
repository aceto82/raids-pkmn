package com.raids.pkmn.pokemon.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.raids.pkmn.pokemon.exception.PokemonNotFoundException;
import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.repository.PokemonRepository;

/**
 * Lógica de uso de Pokémon: búsqueda paginada por nombre y consulta de detalle por ID.
 */
@Service
public class PokemonService {

    private final PokemonRepository pokemonRepository;

    public PokemonService(PokemonRepository pokemonRepository) {
        this.pokemonRepository = pokemonRepository;
    }

    /**
     * Busca Pokémon paginados aplicando un filtro opcional por nombre (sin distinguir mayúsculas).
     */
    public Page<PokemonInfoRecord> search(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        if (search != null && !search.isBlank()) {
            return pokemonRepository.findAllBySearch(search, pageable);
        }
        return pokemonRepository.findAll(pageable);
    }

    /**
     * Devuelve el detalle de un Pokémon por su ID.
     *
     * @throws PokemonNotFoundException si no existe un Pokémon con ese ID.
     */
    public PokemonInfoRecord getPokemon(Long id) {
        return pokemonRepository.findById(id)
                .orElseThrow(() -> new PokemonNotFoundException(id));
    }
}
