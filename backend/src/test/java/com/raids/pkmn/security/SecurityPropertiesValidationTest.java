package com.raids.pkmn.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * Verifica el fail-fast de la configuración de seguridad (change
 * harden-configuration-properties-validation): el bind de {@code app.security.*}
 * inválido debe fallar al arrancar el contexto, en vez de propagar valores
 * inválidos hasta {@link ReturnUrlFilter} o la configuración CORS.
 */
class SecurityPropertiesValidationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class);

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SecurityProperties.class)
    static class TestConfig {
    }

    @Test
    void bindsValidConfiguration() {
        runner.withPropertyValues("app.security.allowed-origins=http://localhost:4200")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    SecurityProperties properties = context.getBean(SecurityProperties.class);
                    assertThat(properties.allowedOrigins()).containsExactly("http://localhost:4200");
                    assertThat(properties.resolvedFrontendOrigin()).isEqualTo("http://localhost:4200");
                });
    }

    @Test
    void failsWhenAllowedOriginsMissing() {
        runner.run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenAllowedOriginsEmpty() {
        runner.withPropertyValues("app.security.allowed-origins=")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void failsWhenAllowedOriginIsBlank() {
        runner.withPropertyValues("app.security.allowed-origins=http://a.example, ,http://b.example")
                .run(context -> assertThat(context).hasFailed());
    }
}
