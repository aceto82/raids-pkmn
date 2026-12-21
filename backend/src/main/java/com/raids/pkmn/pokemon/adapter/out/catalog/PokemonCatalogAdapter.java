package com.raids.pkmn.pokemon.adapter.out.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.application.port.out.PokemonCatalog;
import com.raids.pkmn.pokemon.application.port.out.PokemonPage;
import com.raids.pkmn.pokemon.domain.Pokemon;

/**
 * Implementación en memoria de {@link PokemonCatalog}. Lee el catálogo vigente
 * de {@link PokemonDataLoader} en cada operación: el refresco asíncrono del
 * loader reemplaza la lista de forma atómica (campo {@code volatile}) y este
 * adapter la sirve sin requerir el reinicio de la aplicación. El filtrado y
 * el corte de página se hacen con Java Streams y devuelven {@link PokemonPage}
 * propio, sin tipos de Spring Data.
 */
@Component
public class PokemonCatalogAdapter implements PokemonCatalog {

    private final PokemonDataLoader dataLoader;

    public PokemonCatalogAdapter(PokemonDataLoader dataLoader) {
        this.dataLoader = dataLoader;
    }

    @Override
    public PokemonPage<Pokemon> findAll(int page, int size) {
        return page(dataLoader.getPokemons(), page, size);
    }

    @Override
    public PokemonPage<Pokemon> findAllBySearch(String search, int page, int size) {
        return page(filter(pokemon -> pokemon.name().toLowerCase().contains(search.toLowerCase())), page, size);
    }

    @Override
    public Optional<Pokemon> findById(Long id) {
        return dataLoader.getPokemons().stream().filter(pokemon -> pokemon.id().equals(id)).findFirst();
    }

    @Override
    public Map<Long, Pokemon> findAllByIds(Collection<Long> ids) {
        Set<Long> idSet = Set.copyOf(ids);
        return dataLoader.getPokemons().stream()
                .filter(pokemon -> idSet.contains(pokemon.id()))
                .collect(Collectors.toMap(Pokemon::id, Function.identity()));
    }

    private List<Pokemon> filter(Predicate<Pokemon> predicate) {
        return dataLoader.getPokemons().stream().filter(predicate).toList();
    }

    private PokemonPage<Pokemon> page(List<Pokemon> content, int page, int size) {
        int start = page * size;
        if (start >= content.size()) {
            return new PokemonPage<>(List.of(), page, size, content.size(), totalPages(content.size(), size));
        }
        int end = Math.min(start + size, content.size());
        return new PokemonPage<>(content.subList(start, end), page, size, content.size(),
                totalPages(content.size(), size));
    }

    private static int totalPages(int totalElements, int size) {
        return size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }
}
