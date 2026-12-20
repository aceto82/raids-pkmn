package com.raids.pkmn.pokemon.repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.data.PokemonDataLoader;
import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

/**
 * Implementación en memoria del repositorio de Pokémon.
 * Lee el catálogo vigente de {@link PokemonDataLoader} en cada operación: el refresco
 * asíncrono del loader reemplaza la lista de forma atómica (campo {@code volatile}) y
 * este repositorio la sirve sin requerir el reinicio de la aplicación. El filtrado se
 * hace con Java Streams.
 */
@Component
public class PokemonRepositoryImpl implements PokemonRepository {

    private final PokemonDataLoader dataLoader;

    public PokemonRepositoryImpl(PokemonDataLoader dataLoader) {
        this.dataLoader = dataLoader;
    }

    @Override
    public Page<PokemonInfoRecord> findAll(Pageable pageable) {
        return page(dataLoader.getPokemons(), pageable);
    }

    @Override
    public Page<PokemonInfoRecord> findAllBySearch(String search, Pageable pageable) {
        return page(filter(pokemon -> pokemon.name().toLowerCase().contains(search.toLowerCase())), pageable);
    }

    @Override
    public Optional<PokemonInfoRecord> findById(Long id) {
        return dataLoader.getPokemons().stream().filter(pokemon -> pokemon.id().equals(id)).findFirst();
    }

    @Override
    public Map<Long, PokemonInfoRecord> findAllByIds(Collection<Long> ids) {
        Set<Long> idSet = Set.copyOf(ids);
        return dataLoader.getPokemons().stream()
                .filter(pokemon -> idSet.contains(pokemon.id()))
                .collect(Collectors.toMap(PokemonInfoRecord::id, Function.identity()));
    }

    private List<PokemonInfoRecord> filter(Predicate<PokemonInfoRecord> predicate) {
        return dataLoader.getPokemons().stream().filter(predicate).toList();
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
