package com.raids.pkmn.raid.adapter.out.streaming;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import com.raids.pkmn.raid.application.RaidDetailView;
import com.raids.pkmn.raid.application.port.out.GymView;
import com.raids.pkmn.raid.application.port.out.LevelView;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.domain.Raid;

/**
 * Payload de cable del evento SSE {@code raid_created}: espejo, campo a campo,
 * de la representación JSON que el frontend espera (misma forma que
 * {@code RaidResponse} en la API REST). El adapter de streaming es dueño de
 * este formato; la aplicación solo entrega una {@link RaidDetailView}.
 */
public record RaidSsePayload(
        UUID id,
        GymPayload gym,
        int bossId,
        String bossName,
        List<String> bossTypes,
        boolean bossShiny,
        boolean bossDark,
        SpritesPayload sprites,
        LevelPayload level,
        String gymColor,
        boolean weatherBoosted,
        int round,
        OffsetDateTime raidTime,
        int confirmedCount,
        boolean confirmedByMe,
        boolean canDelete,
        String createdBy) {

    public record GymPayload(UUID id, String name, String address, String city,
                             Coordinates coordinates) {
    }

    public record Coordinates(double latitude, double longitude) {
    }

    public record SpritesPayload(
            @JsonProperty("front_default") String frontDefault,
            @JsonProperty("front_shiny") String frontShiny) {
    }

    public record LevelPayload(UUID id, String description, String icon, String status) {
    }

    public static RaidSsePayload from(RaidDetailView view) {
        Raid raid = view.raid();
        return new RaidSsePayload(
                raid.getId(),
                gymPayload(view.gym()),
                raid.getBossId(),
                raid.getBossName(),
                view.bossTypes(),
                raid.isBossShiny(),
                raid.isBossDark(),
                spritesPayload(view.pokemon()),
                levelPayload(view.level()),
                raid.getGymColor(),
                raid.isWeatherBoosted(),
                raid.getRound(),
                raid.getRaidTime(),
                view.confirmedCount(),
                view.confirmedByMe(),
                view.canDelete(),
                raid.getCreatedBy());
    }

    private static GymPayload gymPayload(GymView gym) {
        return gym == null ? null : new GymPayload(gym.id(), gym.name(), gym.address(), gym.city(),
                new Coordinates(gym.latitude(), gym.longitude()));
    }

    private static LevelPayload levelPayload(LevelView level) {
        return level == null ? null
                : new LevelPayload(level.id(), level.description(), level.icon(), level.status());
    }

    private static SpritesPayload spritesPayload(PokemonView pokemon) {
        if (pokemon == null || (pokemon.frontDefault() == null && pokemon.frontShiny() == null)) {
            return null;
        }
        return new SpritesPayload(pokemon.frontDefault(), pokemon.frontShiny());
    }
}
