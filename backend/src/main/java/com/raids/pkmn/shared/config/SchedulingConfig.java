package com.raids.pkmn.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita el scheduling ({@code @Scheduled}) en un {@code @Configuration}
 * dedicado, fuera de la clase principal, para que los slices de test
 * ({@code @WebMvcTest}, {@code @DataJpaTest}) no lo activen por defecto:
 * un slice que necesite tareas programadas importa esta clase explícitamente
 * con {@code @Import(SchedulingConfig.class)}.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class SchedulingConfig {
}
