package com.raids.pkmn.pokemon.adapter.out.catalog;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import com.raids.pkmn.shared.validation.PositiveDuration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Configuración tipada del catálogo de Pokémon (change introduce-configuration-properties).
 *
 * <p>Bindea {@code pokemon.*} desde {@code application.yml} (fuente única de los
 * defaults: {@code connect-timeout} y {@code read-timeout} se bindean automáticamente
 * a {@link Duration}).
 *
 * <p>Validación fail-fast (change harden-configuration-properties-validation): toda la
 * configuración obligatoria se valida al arrancar ({@code @Validated} con cascada
 * {@code @Valid} a los records anidados); una clave ausente o inválida impide el arranque
 * en vez de fallar aguas abajo o degradar en silencio. Los {@link Duration} son
 * estrictamente positivos vía {@link PositiveDuration} (el {@code @Positive} de Jakarta
 * no acepta {@code Duration}).
 *
 * @param api endpoint y parámetros de la PokeAPI; obligatorios
 * @param data recursos empaquetados del snapshot del catálogo; obligatorios
 */
@Validated
@ConfigurationProperties(prefix = "pokemon")
public record PokemonProperties(@NotNull @Valid Api api, @NotNull @Valid Data data) {

    /**
     * @param baseUrl base de la PokeAPI (ej. {@code https://pokeapi.co/api/v2})
     * @param pageSize tamaño de página de los listados de la PokeAPI
     * @param connectTimeout timeout de conexión del {@code RestClient} de la PokeAPI
     * @param readTimeout timeout de lectura del {@code RestClient} de la PokeAPI
     * @param refreshEnabled si el refresco desde la PokeAPI se activa: gobierna tanto el
     *     refresco inicial tras el arranque como el periódico (en tests se desactiva para
     *     que el contexto sea hermético)
     * @param refreshInterval intervalo entre refrescos periódicos del catálogo
     * @param maxAttempts intentos por ciclo de refresco ante fallos transitorios
     * @param initialBackoff espera inicial entre intentos; se duplica en cada reintento
     */
    public record Api(
            @NotBlank String baseUrl,
            @Positive int pageSize,
            @NotNull @PositiveDuration Duration connectTimeout,
            @NotNull @PositiveDuration Duration readTimeout,
            boolean refreshEnabled,
            @NotNull @PositiveDuration Duration refreshInterval,
            @Min(1) int maxAttempts,
            @NotNull @PositiveDuration Duration initialBackoff) {
    }

    /**
     * @param resource recurso del snapshot de Pokémon (ej. {@code classpath:pokemons.json});
     *     cada entrada incluye sus tipos, así que no hace falta un recurso de tipos aparte
     */
    public record Data(@NotBlank String resource) {
    }
}
