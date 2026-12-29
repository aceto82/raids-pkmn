# Spec Delta

## ADDED Requirements

### Requirement: Keycloak se reinicia automáticamente tras una detención no intencional
El servicio `keycloak` del `docker-compose.yml` base SHALL declarar
`restart: unless-stopped`, igual que los servicios PostgreSQL del stack, para
que Docker lo vuelva a levantar tras una detención no intencional sin
intervención manual, y lo mantenga detenido cuando la parada es intencional.

#### Scenario: Reinicio automático tras un fallo
- **WHEN** el contenedor de Keycloak se detiene por un fallo o reinicio del host
- **THEN** Docker lo reinicia automáticamente y Keycloak vuelve a quedar accesible sin intervención manual

#### Scenario: Parada intencional respetada
- **WHEN** el usuario detiene Keycloak intencionalmente (por ejemplo, `docker compose stop keycloak` o `docker compose down`)
- **THEN** el contenedor permanece detenido y no se reinicia automáticamente

#### Scenario: Política declarada en el stack base
- **WHEN** se inspecciona la configuración resuelta del stack base (`docker compose config`)
- **THEN** el servicio `keycloak` declara `restart: unless-stopped`
