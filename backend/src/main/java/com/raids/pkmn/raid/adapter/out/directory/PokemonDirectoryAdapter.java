package com.raids.pkmn.raid.adapter.out.directory;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;
import com.raids.pkmn.pokemon.repository.PokemonRepository;
import com.raids.pkmn.raid.application.port.out.PokemonDirectory;
import com.raids.pkmn.raid.application.port.out.PokemonView;

/**
 * Adapter de {@link PokemonDirectory} sobre el repositorio del catálogo Pokémon
 * (change decouple-raid-service, nivel N2). Única clase del feature {@code raid}
 * que conoce {@code PokemonRepository}: concentra el acoplamiento hacia
 * {@code pokemon}, traduce el vocabulario de {@code raid} ({@code int bossId}) al
 * {@code Long} del catálogo y mapea el record del catálogo a {@link PokemonView}.
 */
@Component
public class PokemonDirectoryAdapter implements PokemonDirectory {

    private final PokemonRepository pokemonRepository;

    public PokemonDirectoryAdapter(PokemonRepository pokemonRepository) {
        this.pokemonRepository = pokemonRepository;
    }

    @Override
    public Optional<PokemonView> findById(int bossId) {
        return pokemonRepository.findById((long) bossId).map(PokemonDirectoryAdapter::toView);
    }

    @Override
    public Map<Integer, PokemonView> findAllByIds(Collection<Integer> bossIds) {
        List<Long> ids = bossIds.stream().map(Integer::longValue).toList();
        return pokemonRepository.findAllByIds(ids).entrySet().stream()
                .collect(Collectors.toMap(
                        entry -> entry.getKey().intValue(),
                        entry -> toView(entry.getValue())));
    }

    /**
     * Un Pokémon sin el objeto {@code sprites} se representa con una view de campos
     * nulos; {@code RaidService} la traduce a {@code sprites: null}, conservando la
     * semántica anterior al refactor.
     */
    private static PokemonView toView(PokemonInfoRecord pokemon) {
        PokemonSprites sprites = pokemon.sprites();
        return sprites == null
                ? new PokemonView(null, null)
                : new PokemonView(sprites.frontDefault(), sprites.frontShiny());
    }
}
