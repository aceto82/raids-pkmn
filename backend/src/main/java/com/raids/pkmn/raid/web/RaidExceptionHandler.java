package com.raids.pkmn.raid.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.raids.pkmn.gym.response.ErrorResponse;
import com.raids.pkmn.raid.exception.RaidNotFoundException;

/**
 * Manejo de errores de la API de raids (change add-raid-persistence-and-realtime):
 * 404 para raid inexistente o inactiva y 400 para cuerpos de creación inválidos
 * según las restricciones de Bean Validation (change add-raid-request-validation).
 *
 * El 400 de horarios inválidos (IllegalArgumentException) lo cubre el
 * {@code GymExceptionHandler} global ya existente, y el 403 de borrado por un
 * usuario distinto del creador (AccessDeniedException) lo traduce Spring
 * Security, por lo que no se declara aquí para no duplicar handlers.
 */
@RestControllerAdvice
public class RaidExceptionHandler {

    private static final String INVALID_BODY_MESSAGE = "El cuerpo de la petición no es válido";

    @ExceptionHandler(RaidNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRaidNotFound(RaidNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
    }

    /**
     * Cuerpo de creación que incumple las restricciones de
     * {@link RaidCreateRequest}: 400 con el mensaje de la primera violación, en
     * la misma forma {@code ErrorResponse} que el resto de errores de la API
     * (el frontend lee {@code error.message} para el snackbar).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequestBody(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse(INVALID_BODY_MESSAGE);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message));
    }
}