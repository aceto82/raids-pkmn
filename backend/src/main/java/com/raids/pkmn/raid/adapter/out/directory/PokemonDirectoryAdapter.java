package com.raids.pkmn.raid.adapter.out.directory;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.application.PokemonDetailView;
import com.raids.pkmn.pokemon.application.PokemonReadService;
import com.raids.pkmn.raid.application.port.out.PokemonDirectory;
import com.raids.pkmn.raid.application.port.out.PokemonView;

/**
 * Adapter de {@link PokemonDirectory} sobre la aplicación del catálogo
 * Pokémon. Única clase del feature {@code raid} que conoce {@code pokemon}:
 * concentra el acoplamiento hacia {@code pokemon}, delega en
 * {@link PokemonReadService} (nunca en el repositorio del catálogo) y traduce
 * el vocabulario de {@code raid} ({@code int bossId}) al {@code Long} del
 * catálogo, mapeando las views de {@code pokemon} a {@link PokemonView}.
 */
@Component
public class PokemonDirectoryAdapter implements PokemonDirectory {

    private final PokemonReadService pokemonReadService;

    public PokemonDirectoryAdapter(PokemonReadService pokemonReadService) {
        this.pokemonReadService = pokemonReadService;
    }

    @Override
    public Optional<PokemonView> findById(int bossId) {
        return pokemonReadService.findById((long) bossId).map(PokemonDirectoryAdapter::toView);
    }

    @Override
    public Map<Integer, PokemonView> findAllByIds(Collection<Integer> bossIds) {
        List<Long> ids = bossIds.stream().map(Integer::longValue).toList();
        return pokemonReadService.findAllByIds(ids).entrySet().stream()
                .collect(Collectors.toMap(
                        entry -> entry.getKey().intValue(),
                        entry -> toView(entry.getValue())));
    }

    /**
     * Un Pokémon sin sprites se representa con una view de campos nulos;
     * {@code RaidReadService} la traduce a {@code sprites: null}, conservando
     * la semántica anterior al refactor.
     */
    private static PokemonView toView(PokemonDetailView pokemon) {
        return new PokemonView(pokemon.frontDefault(), pokemon.frontShiny());
    }
}
