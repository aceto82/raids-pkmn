package com.raids.pkmn.pokemon.application.port.out;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.shared.pagination.Page;

/**
 * Puerto de salida del feature {@code pokemon} hacia el catálogo: modela la
 * capacidad que el caso de uso necesita (consultas de solo lectura sobre el
 * catálogo vigente), sin conocer la tecnología que lo alimenta (snapshot
 * empaquetado y refresco desde PokeAPI en memoria). Devuelve dominio y
 * {@link Page} propios, sin tipos de Spring Data, JPA ni web.
 */
public interface PokemonCatalog {

    Page<Pokemon> findAll(int page, int size);

    Page<Pokemon> findAllBySearch(String search, int page, int size);

    Optional<Pokemon> findById(Long id);

    /**
     * Pokémon con los ids dados, indexados por su id, resueltos en una sola
     * pasada sobre el catálogo. Los ids inexistentes no aparecen en el mapa.
     */
    Map<Long, Pokemon> findAllByIds(Collection<Long> ids);
}
