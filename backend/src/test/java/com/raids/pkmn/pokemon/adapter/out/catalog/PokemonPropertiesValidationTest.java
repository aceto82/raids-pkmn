package com.raids.pkmn.pokemon.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * Verifica el fail-fast de la configuración del catálogo (change
 * harden-configuration-properties-validation): el bind de {@code pokemon.*}
 * inválido debe fallar al arrancar el contexto, en vez de fallar aguas abajo en
 * {@link PokemonDataLoader} o degradar en silencio.
 */
class PokemonPropertiesValidationTest {

    /** Configuración válida equivalente a la de {@code application.yml}. */
    private static final List<String> VALID = List.of(
            "pokemon.api.base-url=https://pokeapi.co/api/v2",
            "pokemon.api.page-size=100",
            "pokemon.api.connect-timeout=2s",
            "pokemon.api.read-timeout=5s",
            "pokemon.api.refresh-interval=6h",
            "pokemon.api.max-attempts=3",
            "pokemon.api.initial-backoff=5s",
            "pokemon.data.resource=classpath:pokemons.json");

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(PokemonProperties.class)
    static class TestConfig {
    }

    @Test
    void bindsValidConfiguration() {
        runner.withPropertyValues(VALID.toArray(String[]::new))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    PokemonProperties properties = context.getBean(PokemonProperties.class);
                    assertThat(properties.api().baseUrl()).isEqualTo("https://pokeapi.co/api/v2");
                    assertThat(properties.api().pageSize()).isEqualTo(100);
                    assertThat(properties.api().maxAttempts()).isEqualTo(3);
                    assertThat(properties.data().resource()).isEqualTo("classpath:pokemons.json");
                });
    }

    @Test
    void failsWhenApiSectionMissing() {
        runner.run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenBaseUrlBlank() {
        runner.withPropertyValues(replace("pokemon.api.base-url=", VALID))
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenDataResourceBlank() {
        runner.withPropertyValues(replace("pokemon.data.resource=", VALID))
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenPageSizeNotPositive() {
        runner.withPropertyValues(replace("pokemon.api.page-size=0", VALID))
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenMaxAttemptsNotPositive() {
        runner.withPropertyValues(replace("pokemon.api.max-attempts=0", VALID))
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenConnectTimeoutMissing() {
        runner.withPropertyValues(without("pokemon.api.connect-timeout", VALID))
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenConnectTimeoutNotPositive() {
        runner.withPropertyValues(replace("pokemon.api.connect-timeout=0s", VALID))
                .run(context -> assertThat(context).hasFailed());
    }

    private static String[] replace(String replacement, List<String> base) {
        String key = replacement.substring(0, replacement.indexOf('=') + 1);
        return base.stream()
                .map(property -> property.startsWith(key) ? replacement : property)
                .toArray(String[]::new);
    }

    private static String[] without(String keyPrefix, List<String> base) {
        return base.stream()
                .filter(property -> !property.startsWith(keyPrefix))
                .toArray(String[]::new);
    }
}
