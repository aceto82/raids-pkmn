# Spec Delta

## REMOVED Requirements

### Requirement: Tipos de Pokémon desde mapeo estático
**Reason**: El refresco (inicial y periódico) solo reemplazaba la lista de Pokémon, por lo que los ids nuevos entraban sin tipos al quedar el mapa `id→tipos` congelado en el snapshot empaquetado. Los tipos pasan a reconstruirse en cada refresco desde la PokeAPI.
**Migration**: El snapshot empaquetado de tipos se conserva únicamente como fallback del arranque sin red; tras un refresco exitoso manda el mapa reconstruido desde la PokeAPI. Ver el requisito añadido "Tipos de Pokémon refrescados desde la PokeAPI".

## ADDED Requirements

### Requirement: Tipos de Pokémon refrescados desde la PokeAPI
El sistema SHALL reconstruir el mapa `id→tipos` en cada refresco desde la PokeAPI invirtiendo los endpoints de tipos (`/type`), ordenando los tipos de cada Pokémon por su `slot`, y SHALL reemplazar el catálogo y el mapa de tipos como una sola unidad solo cuando el refresco completo (listado de Pokémon y tipos) tenga éxito. El snapshot empaquetado de tipos SHALL seguir siendo el fallback del arranque sin red, y SHALL incluirse en las respuestas de lista y detalle.

#### Scenario: Tipos de un Pokémon nuevo tras el refresco
- **WHEN** la PokeAPI incorpora un Pokémon cuyo id no estaba en el snapshot empaquetado y el refresco tiene éxito
- **THEN** la lista y el detalle de ese Pokémon incluyen sus tipos obtenidos de la PokeAPI, sin requerir reinicio ni regenerar el recurso empaquetado

#### Scenario: Tipos ordenados por slot
- **WHEN** un Pokémon tiene dos tipos y el refresco tiene éxito
- **THEN** sus tipos se devuelven con el tipo primario (slot 1) primero y el secundario (slot 2) después

#### Scenario: Fallo en los tipos conserva catálogo y tipos anteriores
- **WHEN** el listado de Pokémon responde pero la obtención de tipos falla, o viceversa, y se agotan los reintentos
- **THEN** el sistema conserva tanto el catálogo como el mapa de tipos anteriores y los endpoints siguen sirviendo ese estado sin fallar

#### Scenario: Fallback de arranque sin PokeAPI incluye tipos
- **WHEN** la aplicación arranca sin PokeAPI disponible y se consulta la lista o el detalle de un Pokémon
- **THEN** las respuestas incluyen los tipos desde el snapshot empaquetado, sin fallar el arranque

#### Scenario: Id ausente del union de tipos
- **WHEN** un Pokémon del listado no aparece en ningún endpoint de tipos durante el refresco
- **THEN** el refresco tiene éxito y ese Pokémon se sirve con lista de tipos vacía

#### Scenario: Claves no numéricas en el recurso de tipos empaquetado
- **WHEN** el recurso de tipos empaquetado contiene claves no numéricas junto a claves válidas
- **THEN** la aplicación arranca sin fallar, descarta las claves no numéricas y conserva los tipos de las claves válidas

#### Scenario: Recurso de tipos empaquetado ausente o ilegible
- **WHEN** el recurso de tipos empaquetado no está disponible o no puede leerse
- **THEN** la aplicación arranca sin fallar y los Pokémon quedan sin tipos hasta que un refresco exitoso los reconstruya
