package com.raids.pkmn.pokemon.adapter.out.scheduling;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonDataLoader;
import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonProperties;

/**
 * Job de refresco periódico del catálogo de Pokémon desde la PokeAPI
 * (change periodic-pokemon-catalog-refresh).
 * <p>
 * Cada {@code pokemon.api.refresh-interval} (por defecto 6 h) delega el refresco en
 * {@link PokemonDataLoader#refreshFromPokeApi()}, que aplica reintentos con backoff y
 * una guarda anti-solapamiento. El refresco inicial tras el arranque lo dispara el
 * propio loader; aquí solo se programa el ciclo periódico. Se desactiva con
 * {@code pokemon.api.refresh-enabled=false} (hermeticidad de tests).
 */
@Component
public class PokemonCatalogRefreshJob {

    private final PokemonDataLoader dataLoader;
    private final PokemonProperties properties;

    public PokemonCatalogRefreshJob(PokemonDataLoader dataLoader, PokemonProperties properties) {
        this.dataLoader = dataLoader;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${pokemon.api.refresh-interval:6h}",
            initialDelayString = "${pokemon.api.refresh-interval:6h}")
    public void refreshCatalog() {
        if (!properties.api().refreshEnabled()) {
            return;
        }
        dataLoader.refreshFromPokeApi();
    }
}
