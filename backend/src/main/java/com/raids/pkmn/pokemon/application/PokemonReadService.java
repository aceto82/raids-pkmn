package com.raids.pkmn.pokemon.application;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.raids.pkmn.pokemon.application.port.out.PokemonCatalog;
import com.raids.pkmn.pokemon.application.port.out.PokemonPage;
import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;
import com.raids.pkmn.pokemon.domain.exception.PokemonNotFoundException;

/**
 * Caso de uso de lectura de Pokémon: búsqueda paginada por nombre y consulta
 * de detalle por ID. Traduce el dominio del catálogo a views de aplicación;
 * no conoce tipos de Spring Data, JPA ni web. Único servicio del feature:
 * el catálogo es solo de lectura, sin escritura ni comandos.
 */
@Service
public class PokemonReadService {

    private final PokemonCatalog pokemonCatalog;

    public PokemonReadService(PokemonCatalog pokemonCatalog) {
        this.pokemonCatalog = pokemonCatalog;
    }

    /**
     * Busca Pokémon paginados aplicando un filtro opcional por nombre (sin distinguir mayúsculas).
     */
    public PokemonPage<PokemonSummaryView> search(String search, int page, int size) {
        PokemonPage<Pokemon> result = search != null && !search.isBlank()
                ? pokemonCatalog.findAllBySearch(search, page, size)
                : pokemonCatalog.findAll(page, size);
        return new PokemonPage<>(
                result.content().stream().map(PokemonReadService::toSummary).toList(),
                result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    /**
     * Devuelve el detalle de un Pokémon por su ID.
     *
     * @throws PokemonNotFoundException si no existe un Pokémon con ese ID.
     */
    public PokemonDetailView getPokemon(Long id) {
        return findById(id).orElseThrow(() -> new PokemonNotFoundException(id));
    }

    /**
     * Detalle de un Pokémon por su ID, si existe. Camino tolerante para
     * consumidores que no tratan un jefe ausente como error.
     */
    public Optional<PokemonDetailView> findById(Long id) {
        return pokemonCatalog.findById(id).map(PokemonReadService::toDetail);
    }

    /**
     * Detalles de los Pokémon con los ids dados, indexados por su id.
     * Los ids inexistentes no aparecen en el mapa.
     */
    public Map<Long, PokemonDetailView> findAllByIds(Collection<Long> ids) {
        return pokemonCatalog.findAllByIds(ids).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> toDetail(entry.getValue())));
    }

    private static PokemonSummaryView toSummary(Pokemon pokemon) {
        return new PokemonSummaryView(pokemon.id(), pokemon.name(), pokemon.types(), pokemon.spriteUrl());
    }

    private static PokemonDetailView toDetail(Pokemon pokemon) {
        PokemonSprites sprites = pokemon.sprites();
        return sprites == null
                ? new PokemonDetailView(pokemon.id(), pokemon.name(), pokemon.types(), null, null)
                : new PokemonDetailView(pokemon.id(), pokemon.name(), pokemon.types(),
                        sprites.frontDefault(), sprites.frontShiny());
    }
}
