package com.raids.pkmn.user.domain;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Equipo de la cuenta principal en el juego (change add-user-profile). Solo
 * los tres equipos de Pokémon GO; el {@code white} de los gimnasios no aplica
 * a una cuenta. Se expone en JSON en minúsculas ({@code red}, {@code yellow},
 * {@code blue}) y se persiste como {@code STRING} del nombre del enum.
 */
public enum Team {

    RED("red"),
    YELLOW("yellow"),
    BLUE("blue");

    private final String value;

    Team(String value) {
        this.value = value;
    }

    /** Valor expuesto en JSON (minúsculas). */
    @JsonValue
    public String getValue() {
        return value;
    }

    /**
     * Resuelve un equipo a partir de su valor JSON, sin distinguir mayúsculas.
     *
     * @return el equipo, o {@link java.util.Optional#empty()} si el valor no es uno de los permitidos.
     */
    public static java.util.Optional<Team> fromValue(String value) {
        if (value == null) {
            return java.util.Optional.empty();
        }
        for (Team team : values()) {
            if (team.value.equalsIgnoreCase(value)) {
                return java.util.Optional.of(team);
            }
        }
        return java.util.Optional.empty();
    }
}
