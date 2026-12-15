package com.raids.pkmn.pokemon.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.raids.pkmn.gym.response.ErrorResponse;
import com.raids.pkmn.pokemon.exception.PokemonNotFoundException;

/**
 * Manejo de errores de la API de Pokémon: 404 para Pokémon inexistente.
 */
@RestControllerAdvice
public class PokemonExceptionHandler {

    @ExceptionHandler(PokemonNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePokemonNotFound(PokemonNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
    }
}
