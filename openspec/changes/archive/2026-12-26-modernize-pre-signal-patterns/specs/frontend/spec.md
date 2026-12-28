# Spec Delta

## MODIFIED Requirements

### Requirement: Tema oscuro
El sistema SHALL permitir alternar entre el tema claro y el tema oscuro. La elección del usuario SHALL persistir entre recargas, y mientras no exista una elección guardada el tema SHALL seguir la preferencia del sistema (`prefers-color-scheme`).

#### Scenario: Alternar tema
- **WHEN** un usuario pulsa el botón de tema
- **THEN** la app cambia entre el tema claro y el tema oscuro

#### Scenario: Persistencia de la elección
- **WHEN** un usuario alterna el tema y recarga la aplicación
- **THEN** la app restaura el tema elegido antes de la recarga

#### Scenario: Seguir al sistema sin elección guardada
- **WHEN** no hay tema guardado y el sistema cambia su preferencia claro/oscuro
- **THEN** la app aplica el tema correspondiente a la nueva preferencia del sistema

#### Scenario: Elección guardada prevalece sobre el sistema
- **WHEN** hay un tema guardado y el sistema cambia su preferencia claro/oscuro
- **THEN** la app conserva el tema guardado y no lo sobrescribe
