package com.raids.pkmn.shared.web;

import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.raids.pkmn.gym.domain.exception.GymDailyLimitExceededException;
import com.raids.pkmn.gym.domain.exception.GymNotFoundException;
import com.raids.pkmn.gym.domain.exception.InvalidGymException;
import com.raids.pkmn.pokemon.domain.exception.PokemonNotFoundException;
import com.raids.pkmn.raid.domain.exception.InvalidRaidException;
import com.raids.pkmn.raid.domain.exception.InvalidRaidScheduleException;
import com.raids.pkmn.raid.domain.exception.RaidLimitExceededException;
import com.raids.pkmn.raid.domain.exception.RaidNotFoundException;
import com.raids.pkmn.raid.domain.exception.UnknownGymException;
import com.raids.pkmn.raid.domain.exception.UnknownLevelException;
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
 *   <li>403 con el mensaje real de la excepción para acceso denegado
 *       ({@link AccessDeniedException}, p. ej. eliminar una raid ajena).</li>
 *   <li>500 con mensaje genérico para excepciones inesperadas.</li>
 * </ul>
 *
 * Una excepción inesperada debe ser 500 con un mensaje genérico —no un 4xx con su
 * mensaje interno posiblemente sensible— y la excepción real se registra en los
 * logs del servidor para su diagnóstico (diseño D7 del change).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String INVALID_BODY_MESSAGE = "El cuerpo de la petición no es válido";
    private static final String INVALID_PARAMS_MESSAGE = "Parámetros de la petición no válidos";
    private static final String INVALID_REQUEST_MESSAGE = "Petición no válida";
    private static final String UNEXPECTED_ERROR_MESSAGE = "Error interno del servidor";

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

    /** Límite diario de creación de gimnasios alcanzado: 429. */
    @ExceptionHandler(GymDailyLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleGymDailyLimitExceeded(GymDailyLimitExceededException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(new ErrorResponse(HttpStatus.TOO_MANY_REQUESTS.value(), ex.getMessage()));
    }

    /**
     * Acceso denegado: 403 con el mensaje real de la excepción (controlado por la
     * aplicación y no sensible, p. ej. "Solo el creador de la raid puede
     * eliminarla"). Sin handler explícito, la excepción la atrapa
     * {@code ExceptionTranslationFilter} y el mensaje se pierde en el 403 default
     * del contenedor (change harden-backend-robustness).
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(HttpStatus.FORBIDDEN.value(), ex.getMessage()));
    }

    /** Validaciones de negocio de raids (horario y referencias inexistentes): 400. */
    @ExceptionHandler({InvalidRaidScheduleException.class, UnknownGymException.class, UnknownLevelException.class})
    public ResponseEntity<ErrorResponse> handleInvalidRaidRequest(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }

    /**
     * Invariantes de dominio incumplidos al crear una raid (change
     * add-domain-invariants-raid-gym): 400 con el mensaje del dominio, para que
     * un caller que no pasa por la validación web reciba la misma respuesta que
     * el borde HTTP en vez del 500 genérico.
     */
    @ExceptionHandler(InvalidRaidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRaid(InvalidRaidException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }

    /** Invariantes de dominio incumplidos al crear o moderar un gimnasio: 400. */
    @ExceptionHandler(InvalidGymException.class)
    public ResponseEntity<ErrorResponse> handleInvalidGym(InvalidGymException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }

    /** Parámetros de consulta inválidos del filtro de cercanía: 400 con mensaje descriptivo. */
    @ExceptionHandler(InvalidQueryParameterException.class)
    public ResponseEntity<ErrorResponse> handleInvalidQueryParameter(InvalidQueryParameterException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }

    /**
     * Excepciones inesperadas: 500 con mensaje genérico y la excepción real
     * registrada en el servidor (diseño D7). Las excepciones de framework que
     * transportan su propio status —las que implementan
     * {@code org.springframework.web.ErrorResponse}, p. ej. ruta inexistente → 404
     * o método no permitido → 405— y las que {@code DefaultHandlerExceptionResolver}
     * mapea explícitamente (JSON malformado → 400, media type no soportado → 415…)
     * conservan ese status en vez de degradarse a 500 (change harden-backend-robustness).
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception ex) {
        Integer status = ex instanceof org.springframework.web.ErrorResponse frameworkException
                ? frameworkException.getStatusCode().value()
                : frameworkRequestStatus(ex);
        if (status == null) {
            log.error("Excepción inesperada al procesar una petición", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), UNEXPECTED_ERROR_MESSAGE));
        }
        if (status >= 400 && status < 500) {
            return ResponseEntity.status(status).body(new ErrorResponse(status, INVALID_REQUEST_MESSAGE));
        }
        log.error("Excepción de framework con status {} al procesar una petición", status, ex);
        return ResponseEntity.status(status).body(new ErrorResponse(status, UNEXPECTED_ERROR_MESSAGE));
    }

    /**
     * Status que {@code DefaultHandlerExceptionResolver} daría a las excepciones de
     * framework que no implementan {@code org.springframework.web.ErrorResponse}
     * (Spring Framework 7): se preservan para no degradar a 500 los 4xx conocidos
     * de la API. {@code null} si la excepción no es una de esas.
     */
    private static Integer frameworkRequestStatus(Exception ex) {
        if (ex instanceof HttpMessageNotReadableException
                || ex instanceof MethodArgumentTypeMismatchException
                || ex instanceof MissingServletRequestParameterException) {
            return HttpStatus.BAD_REQUEST.value();
        }
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            return HttpStatus.UNSUPPORTED_MEDIA_TYPE.value();
        }
        if (ex instanceof HttpMediaTypeNotAcceptableException) {
            return HttpStatus.NOT_ACCEPTABLE.value();
        }
        return null;
    }
}
