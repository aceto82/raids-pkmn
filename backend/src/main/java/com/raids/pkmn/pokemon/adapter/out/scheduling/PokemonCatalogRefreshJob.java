package com.raids.pkmn.pokemon.adapter.out.scheduling;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonDataLoader;
import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonProperties;

/**
 * Job de refresco periódico del catálogo de Pokémon desde la PokeAPI
 * (change periodic-pokemon-catalog-refresh).
 * <p>
 * Cada {@code pokemon.api.refresh-interval} (por defecto 6 h) despacha el refresco en un
 * thread virtual en vez de ejecutarlo en el hilo del scheduler: el refresco hace llamadas
 * HTTP y espera entre reintentos (change extract-pokeapi-client), y bloquear el scheduler
 * pospondría cualquier otra tarea programada. El refresco inicial tras el arranque lo
 * dispara el propio loader; aquí solo se programa el ciclo periódico. Se desactiva con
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
        // Thread virtual, igual que el refresco inicial tras el arranque: la E/S y el backoff
        // ocurren fuera del hilo del scheduler. La guarda anti-solapamiento del loader impide
        // que un ciclo largo se solape con el siguiente.
        Thread.ofVirtual().name("pokemon-catalog-refresh").start(dataLoader::refreshFromPokeApi);
    }
}
