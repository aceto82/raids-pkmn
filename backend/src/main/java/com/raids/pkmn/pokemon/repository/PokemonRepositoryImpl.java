package com.raids.pkmn.pokemon.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.data.PokemonDataLoader;
import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

/**
 * Implementación en memoria del repositorio de Pokémon.
 * Los datos se cargan una única vez desde {@link PokemonDataLoader} y se filtran con Java Streams.
 */
@Component
public class PokemonRepositoryImpl implements PokemonRepository {

    private final List<PokemonInfoRecord> pokemons;

    @Autowired
    public PokemonRepositoryImpl(PokemonDataLoader dataLoader) {
        this.pokemons = dataLoader.getPokemons();
    }

    @Override
    public Page<PokemonInfoRecord> findAll(Pageable pageable) {
        return page(pokemons, pageable);
    }

    @Override
    public Page<PokemonInfoRecord> findAllBySearch(String search, Pageable pageable) {
        return page(filter(pokemon -> pokemon.name().toLowerCase().contains(search.toLowerCase())), pageable);
    }

    @Override
    public Optional<PokemonInfoRecord> findById(Long id) {
        return pokemons.stream().filter(pokemon -> pokemon.id().equals(id)).findFirst();
    }

    private List<PokemonInfoRecord> filter(Predicate<PokemonInfoRecord> predicate) {
        return pokemons.stream().filter(predicate).toList();
    }

    private Page<PokemonInfoRecord> page(List<PokemonInfoRecord> content, Pageable pageable) {
        int start = (int) pageable.getOffset();
        if (start >= content.size()) {
            return PageableExecutionUtils.getPage(List.of(), pageable, content::size);
        }
        int end = Math.min(start + pageable.getPageSize(), content.size());
        return PageableExecutionUtils.getPage(content.subList(start, end), pageable, content::size);
    }
}
