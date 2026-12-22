package com.raids.pkmn.raid.adapter.in.web;

import com.raids.pkmn.gym.domain.GpsCoordinates;
import com.raids.pkmn.gym.adapter.in.web.GymResponse;
import com.raids.pkmn.level.adapter.in.web.LevelResponse;
import com.raids.pkmn.raid.application.RaidDetailView;
import com.raids.pkmn.raid.application.port.out.GymView;
import com.raids.pkmn.raid.application.port.out.LevelView;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.application.port.out.RaidPage;
import com.raids.pkmn.raid.domain.Raid;

/**
 * Mapeo de las vistas de aplicación ({@link RaidDetailView}) a los DTOs de
 * respuesta de la API: único lugar del adapter web donde se ensamblan
 * {@link GymResponse}, {@link LevelResponse} y {@link RaidSprites}.
 */
public final class RaidResponseAssembler {

    private RaidResponseAssembler() {
    }

    public static RaidResponse toResponse(RaidDetailView view) {
        Raid raid = view.raid();
        return RaidResponse.of(raid, gymResponse(view.gym()), levelResponse(view.level()),
                sprites(view.pokemon()), view.bossTypes(), view.confirmedCount(),
                view.confirmedByMe(), view.canDelete(), view.distanceKm());
    }

    public static RaidPageResponse toPageResponse(RaidPage<RaidDetailView> page) {
        return new RaidPageResponse(
                page.content().stream().map(RaidResponseAssembler::toResponse).toList(),
                page.totalPages(), page.totalElements(), page.page(), page.size());
    }

    private static GymResponse gymResponse(GymView gym) {
        // GymDirectory solo resuelve gimnasios ACTIVO: el estado es conocido.
        return gym == null ? null : new GymResponse(gym.id(), gym.name(), gym.address(), gym.city(),
                new GpsCoordinates(gym.latitude(), gym.longitude()), null,
                com.raids.pkmn.gym.domain.GymStatus.ACTIVO, null, null);
    }

    private static LevelResponse levelResponse(LevelView level) {
        return level == null ? null
                : new LevelResponse(level.id(), level.description(), level.icon(), level.status());
    }

    private static RaidSprites sprites(PokemonView pokemon) {
        if (pokemon == null || (pokemon.frontDefault() == null && pokemon.frontShiny() == null)) {
            return null;
        }
        return new RaidSprites(pokemon.frontDefault(), pokemon.frontShiny());
    }
}
