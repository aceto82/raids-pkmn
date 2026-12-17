# Spec Delta

## ADDED Requirements

### Requirement: El backend consolida su configuración en un único archivo
El backend SHALL mantener toda su configuración de Spring Boot en un único archivo
`application.yml` dentro de `backend/src/main/resources/`, y SHALL NOT mantener un archivo
`application.properties` en paralelo. Los valores configurables mediante variables de
entorno (`RAIDS_DB_*`, `KEYCLOAK_*`, `APP_SECURITY_*`) SHALL conservar su resolución mediante
placeholders dentro del mismo archivo YAML.

#### Scenario: Único archivo de configuración
- **WHEN** un desarrollador inspecciona `backend/src/main/resources/`
- **THEN** encuentra un único `application.yml` con la configuración de servidor, datasource,
  JPA/Flyway, OAuth2 y catálogo Pokémon, y no existe `application.properties`

#### Scenario: La consolidación no cambia el comportamiento
- **WHEN** el backend arranca con el `.env` del repositorio y las variables de entorno de
  desarrollo
- **THEN** la configuración resuelta es equivalente a la que proporcionaban conjuntamente
  `application.yml` y `application.properties` antes de la consolidación (mismos valores y
  mismos overrides por variable de entorno)