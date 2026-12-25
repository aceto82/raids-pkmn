# Spec Delta

## ADDED Requirements

### Requirement: Refresco periódico del catálogo
El sistema SHALL refrescar el catálogo de Pokémon periódicamente desde la PokeAPI mientras la aplicación está en ejecución, sin requerir reinicio, y SHALL no ejecutar dos refrescos en paralelo.

#### Scenario: Refresco periódico sin reinicio
- **WHEN** transcurre el intervalo de refresco periódico con la aplicación en ejecución y la PokeAPI está disponible
- **THEN** el catálogo en memoria se actualiza de forma atómica con el Pokédex completo obtenido de la PokeAPI, sin que sea necesario reiniciar la aplicación

#### Scenario: Refresco periódico no solapa ejecuciones
- **WHEN** un refresco periódico se dispara mientras otro refresco ya está en curso
- **THEN** el refresco solapado no inicia una segunda obtención concurrente y el catálogo se reemplaza como máximo una vez por ciclo completado

### Requirement: Reintentos con backoff en el refresco del catálogo
El sistema SHALL reintentar el refresco del catálogo ante fallos transitorios de la PokeAPI, esperando un intervalo creciente entre intentos, y SHALL conservar el último catálogo válido cuando se agotan los intentos.

#### Scenario: Fallo transitorio recuperado por reintento
- **WHEN** un refresco falla transitoriamente y un intento posterior obtiene el Pokédex completo
- **THEN** el catálogo en memoria se actualiza con los datos obtenidos y no se registra el fallo como definitivo

#### Scenario: Reintentos agotados conservan el último catálogo
- **WHEN** todos los intentos de un ciclo de refresco fallan
- **THEN** el sistema conserva el catálogo anterior (snapshot o último refresco exitoso) y el endpoint `/api/v1/pokemons` sigue sirviendo ese catálogo sin fallar
