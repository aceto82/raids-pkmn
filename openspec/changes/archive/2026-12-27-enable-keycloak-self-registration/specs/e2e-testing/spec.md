# Spec Delta

## ADDED Requirements

### Requirement: La suite verifica el auto-registro
La suite end-to-end SHALL cubrir el auto-registro de un usuario nuevo
desde la página de login de Keycloak hasta la sesión autenticada en la
aplicación, usando credenciales generadas en tiempo de ejecución.

#### Scenario: Registro exitoso queda autenticado
- **WHEN** un visitante se registra con un email no usado y una
  contraseña válida desde la página de login
- **THEN** la aplicación muestra la sesión autenticada del usuario recién
  registrado

#### Scenario: Usuario registrado con rol por defecto
- **WHEN** un visitante completa el registro con un email no usado
- **THEN** el usuario recién registrado posee el rol `ROLE_USER` y no
  posee el rol `ROLE_ADMIN`

#### Scenario: Registro con email ya registrado es rechazado
- **WHEN** un visitante intenta registrarse con un email que ya tiene una
  cuenta en el realm
- **THEN** el sistema rechaza el registro y no establece ninguna sesión
  autenticada
