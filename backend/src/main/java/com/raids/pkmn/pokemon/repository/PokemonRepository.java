package com.raids.pkmn.pokemon.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

/**
 * Repositorio de Pokémon con soporte de paginación y búsqueda por nombre.
 */
public interface PokemonRepository {

    Page<PokemonInfoRecord> findAll(Pageable pageable);

    Page<PokemonInfoRecord> findAllBySearch(String search, Pageable pageable);

    Optional<PokemonInfoRecord> findById(Long id);
}
