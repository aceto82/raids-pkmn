package com.raids.pkmn.pokemon.domain.exception;

/**
 * Excepción lanzada cuando un Pokémon no existe.
 */
public class PokemonNotFoundException extends RuntimeException {

    public PokemonNotFoundException(Long id) {
        super("No se encontró el Pokémon con id " + id);
    }
}
