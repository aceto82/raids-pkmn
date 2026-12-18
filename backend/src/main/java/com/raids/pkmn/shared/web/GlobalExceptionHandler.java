package com.raids.pkmn.shared.web;

import jakarta.validation.ConstraintViolationException;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import com.raids.pkmn.gym.exception.GymNotFoundException;
import com.raids.pkmn.pokemon.exception.PokemonNotFoundException;
import com.raids.pkmn.raid.exception.InvalidRaidScheduleException;
import com.raids.pkmn.raid.exception.RaidLimitExceededException;
import com.raids.pkmn.raid.exception.RaidNotFoundException;
import com.raids.pkmn.raid.exception.UnknownGymException;
import com.raids.pkmn.raid.exception.UnknownLevelException;
import com.raids.pkmn.shared.response.ErrorResponse;

/**
 * Manejo global de errores de la API (change harden-pagination-and-exception-handling):
 * sustituye a los tres {@code @RestControllerAdvice} por feature (gym, pokemon y
 * raid), que duplicaban boilerplate y gobernaban toda la aplicación por accidente
 * (ninguno estaba acotado con {@code basePackages}/{@code assignableTypes}).
 *
 * <ul>
 *   <li>404 para las excepciones de "no encontrado" de las tres features.</li>
 *   <li>400 para cuerpos de petición inválidos (Bean Validation), parámetros de
 *       consulta inválidos ({@link HandlerMethodValidationException} y
 *       {@link ConstraintViolationException}, p. ej. paginación negativa) y las
 *       validaciones de negocio de raids.</li>
 * </ul>
 *
 * No hay handler genérico de {@code IllegalArgumentException}: una excepción
 * inesperada debe ser 500 y no un 400 con su mensaje interno posiblemente sensible
 * (diseño D7 del change).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String INVALID_BODY_MESSAGE = "El cuerpo de la petición no es válido";
    private static final String INVALID_PARAMS_MESSAGE = "Parámetros de la petición no válidos";

    @ExceptionHandler({GymNotFoundException.class, PokemonNotFoundException.class, RaidNotFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
    }

    /**
     * Cuerpo de petición que incumple las restricciones de Bean Validation: 400
     * con el mensaje de la primera violación, en la misma forma
     * {@code ErrorResponse} que el resto de errores de la API (el frontend lee
     * {@code error.message} para el snackbar).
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

    /**
     * Parámetros de consulta inválidos (p. ej. paginación negativa): 400. Spring
     * valida los parámetros de los controllers con
     * {@link HandlerMethodValidationException} (Framework 6.1+); esta excepción
     * hereda de {@code ResponseStatusException}, así que sin handler explícito la
     * respuesta perdería el shape {@code ErrorResponse}.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex) {
        String message = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream())
                .findFirst()
                .map(MessageSourceResolvable::getDefaultMessage)
                .orElse(INVALID_PARAMS_MESSAGE);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message));
    }

    /** Validación de métodos fuera de controllers (p. ej. servicios {@code @Validated}): 400. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .findFirst()
                .map(violation -> violation.getMessage())
                .orElse(INVALID_PARAMS_MESSAGE);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message));
    }

    /** Validaciones de negocio de raids (horario y referencias inexistentes): 400. */
    /**
     * Límite de raids activas por usuario alcanzado: 409 Conflict, porque el
     * cuerpo de la petición es válido y el conflicto es de estado del usuario
     * (change unify-naming-and-harden-raids).
     */
    @ExceptionHandler(RaidLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleRaidLimitExceeded(RaidLimitExceededException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage()));
    }

    @ExceptionHandler({InvalidRaidScheduleException.class, UnknownGymException.class, UnknownLevelException.class})
    public ResponseEntity<ErrorResponse> handleInvalidRaidRequest(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }
}
