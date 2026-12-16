package com.raids.pkmn.raid.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.raids.pkmn.gym.response.ErrorResponse;
import com.raids.pkmn.raid.exception.RaidNotFoundException;

/**
 * Manejo de errores de la API de raids (change add-raid-persistence-and-realtime):
 * 404 para raid inexistente o inactiva.
 *
 * El 400 de horarios inválidos (IllegalArgumentException) lo cubre el
 * {@code GymExceptionHandler} global ya existente, y el 403 de borrado por un
 * usuario distinto del creador (AccessDeniedException) lo traduce Spring
 * Security, por lo que no se declara aquí para no duplicar handlers.
 */
@RestControllerAdvice
public class RaidExceptionHandler {

    @ExceptionHandler(RaidNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRaidNotFound(RaidNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
    }
}