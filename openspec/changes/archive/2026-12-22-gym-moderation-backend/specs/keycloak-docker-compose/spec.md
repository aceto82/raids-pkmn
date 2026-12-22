# Spec Delta

## ADDED Requirements

### Requirement: Roles de realm admin y user provistos
El realm de la aplicación SHALL definir los roles de realm `admin` y `user` y SHALL crearlos sin pasos manuales en el primer arranque. La asignación de `admin` a un usuario SHALL hacerse de forma explícita (consola de administración o provisioning), nunca por defecto.

#### Scenario: Primer arranque con roles definidos
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos de Keycloak
- **THEN** el realm arranca con los roles de realm `admin` y `user` ya definidos

#### Scenario: Usuario nuevo sin rol admin
- **WHEN** se crea un usuario en el realm sin asignarle ningún rol
- **THEN** el usuario SHALL no poseer el rol `admin` y el backend lo tratará como usuario común

#### Scenario: Export de roles sin secretos
- **WHEN** se inspecciona el realm exportado versionado
- **THEN** no contiene secretos de cliente ni contraseñas de usuario, y la definición de los roles no incluye asignación implícita de `admin`
