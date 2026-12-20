package com.raids.pkmn.pokemon.repository;

import java.util.Collection;
import java.util.Map;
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

    /**
     * Pokémon con los ids dados, indexados por su id, resueltos en una sola
     * pasada sobre el catálogo (change decouple-raid-service, hallazgo 9 del
     * informe de revisión 2026-12-18). Los ids inexistentes no aparecen en el
     * mapa; sirve para resolver en lote las claves de una página de raids.
     */
    Map<Long, PokemonInfoRecord> findAllByIds(Collection<Long> ids);
}
