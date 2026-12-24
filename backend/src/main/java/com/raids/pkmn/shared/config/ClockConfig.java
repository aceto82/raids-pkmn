package com.raids.pkmn.shared.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración compartida: reloj del sistema como bean único para que los
 * servicios que gobiernan ventanas temporales reciban un {@code Clock}
 * inyectable en lugar de leer el reloj del sistema directamente.
 */
@Configuration
public class ClockConfig {

    /**
     * Reloj con la zona por defecto del JVM, preservando la semántica de
     * {@code OffsetDateTime.now()} (mismo instante y mismo offset).
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
