package com.raids.pkmn.shared.web;

import java.util.List;

import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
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
import com.raids.pkmn.user.domain.exception.InvalidUserProfileException;

/**
 * Manejo global de errores de la API (change harden-pagination-and-exception-handling,
 * migrado a {@code ProblemDetail} en change add-openapi-and-problem-detail):
 * sustituye a los tres {@code @RestControllerAdvice} por feature (gym, pokemon y
 * raid), que duplicaban boilerplate y gobernaban toda la aplicación por accidente
 * (ninguno estaba acotado con {@code basePackages}/{@code assignableTypes}).
 *
 * Todo error responde con un cuerpo {@code ProblemDetail} (RFC 9457): {@code status}
 * con el código HTTP y {@code detail} con el mensaje legible (el frontend lee
 * {@code error.detail} para el snackbar). Los handlers de validación añaden además
 * la extensión {@code errors} con todas las violaciones ({@code field} +
 * {@code message}).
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
    public ResponseEntity<ProblemDetail> handleNotFound(RuntimeException ex) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Cuerpo de petición que incumple las restricciones de Bean Validation: 400
     * con el mensaje de la primera violación en {@code detail} y la extensión
     * {@code errors} con todas las violaciones detectadas (campo + mensaje).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleInvalidRequestBody(MethodArgumentNotValidException ex) {
        List<FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldError(error.getField(), error.getDefaultMessage()))
                .toList();
        return validationProblem(errors, INVALID_BODY_MESSAGE);
    }

    /**
     * Parámetros de consulta inválidos (p. ej. paginación negativa): 400. Spring
     * valida los parámetros de los controllers con
     * {@link HandlerMethodValidationException} (Framework 6.1+); esta excepción
     * hereda de {@code ResponseStatusException}, así que sin handler explícito la
     * respuesta perdería el shape {@code ProblemDetail}.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ProblemDetail> handleMethodValidation(HandlerMethodValidationException ex) {
        List<FieldError> errors = ex.getParameterValidationResults().stream()
                .map(result -> new FieldError(
                        result.getMethodParameter().getParameterName(),
                        result.getResolvableErrors().stream()
                                .findFirst()
                                .map(org.springframework.context.MessageSourceResolvable::getDefaultMessage)
                                .orElse(null)))
                .toList();
        return validationProblem(errors, INVALID_PARAMS_MESSAGE);
    }

    /** Validación de métodos fuera de controllers (p. ej. servicios {@code @Validated}): 400. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldError> errors = ex.getConstraintViolations().stream()
                .map(violation -> new FieldError(violation.getPropertyPath().toString(), violation.getMessage()))
                .toList();
        return validationProblem(errors, INVALID_PARAMS_MESSAGE);
    }

    /**
     * Límite de raids activas por usuario alcanzado: 409 Conflict, porque el
     * cuerpo de la petición es válido y el conflicto es de estado del usuario
     * (change unify-naming-and-harden-raids).
     */
    @ExceptionHandler(RaidLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleRaidLimitExceeded(RaidLimitExceededException ex) {
        return problem(HttpStatus.CONFLICT, ex.getMessage());
    }

    /** Límite diario de creación de gimnasios alcanzado: 429. */
    @ExceptionHandler(GymDailyLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleGymDailyLimitExceeded(GymDailyLimitExceededException ex) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    /**
     * Acceso denegado: 403 con el mensaje real de la excepción (controlado por la
     * aplicación y no sensible, p. ej. "Solo el creador de la raid puede
     * eliminarla"). Sin handler explícito, la excepción la atrapa
     * {@code ExceptionTranslationFilter} y el mensaje se pierde en el 403 default
     * del contenedor (change harden-backend-robustness).
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    /** Validaciones de negocio de raids (horario y referencias inexistentes): 400. */
    @ExceptionHandler({InvalidRaidScheduleException.class, UnknownGymException.class, UnknownLevelException.class})
    public ResponseEntity<ProblemDetail> handleInvalidRaidRequest(RuntimeException ex) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Invariantes de dominio incumplidos al crear una raid (change
     * add-domain-invariants-raid-gym): 400 con el mensaje del dominio, para que
     * un caller que no pasa por la validación web reciba la misma respuesta que
     * el borde HTTP en vez del 500 genérico.
     */
    @ExceptionHandler(InvalidRaidException.class)
    public ResponseEntity<ProblemDetail> handleInvalidRaid(InvalidRaidException ex) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Invariantes de dominio incumplidos al crear o moderar un gimnasio: 400. */
    @ExceptionHandler(InvalidGymException.class)
    public ResponseEntity<ProblemDetail> handleInvalidGym(InvalidGymException ex) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Invariantes de dominio incumplidos al actualizar el perfil de usuario: 400. */
    @ExceptionHandler(InvalidUserProfileException.class)
    public ResponseEntity<ProblemDetail> handleInvalidUserProfile(InvalidUserProfileException ex) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Parámetros de consulta inválidos del filtro de cercanía: 400 con mensaje descriptivo. */
    @ExceptionHandler(InvalidQueryParameterException.class)
    public ResponseEntity<ProblemDetail> handleInvalidQueryParameter(InvalidQueryParameterException ex) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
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
    public ResponseEntity<ProblemDetail> handleUnexpectedException(Exception ex) {
        Integer status = ex instanceof org.springframework.web.ErrorResponse frameworkException
                ? frameworkException.getStatusCode().value()
                : frameworkRequestStatus(ex);
        if (status == null) {
            log.error("Excepción inesperada al procesar una petición", ex);
            return problem(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_ERROR_MESSAGE);
        }
        if (status >= 400 && status < 500) {
            return problem(HttpStatus.valueOf(status), INVALID_REQUEST_MESSAGE);
        }
        log.error("Excepción de framework con status {} al procesar una petición", status, ex);
        return problem(HttpStatus.valueOf(status), UNEXPECTED_ERROR_MESSAGE);
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, detail));
    }

    /**
     * 400 de validación: {@code detail} con el primer mensaje (el frontend lo
     * muestra tal cual) y la extensión {@code errors} con todas las violaciones.
     */
    private static ResponseEntity<ProblemDetail> validationProblem(List<FieldError> errors, String fallbackMessage) {
        String detail = errors.isEmpty() || errors.getFirst().message() == null
                ? fallbackMessage
                : errors.getFirst().message();
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setProperty("errors", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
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

    /** Violación de validación expuesta en la extensión {@code errors}. */
    private record FieldError(String field, String message) {
    }
}
