# Spec Delta

## REMOVED Requirements

### Requirement: Tipos de Pokémon refrescados desde la PokeAPI
**Reason**: Su texto y dos de sus escenarios declaraban que el snapshot empaquetado de tipos era el fallback del arranque sin red, pero desde `refresh-pokemon-types-from-pokeapi` los tipos del arranque salen de los `types` embebidos en el snapshot de Pokémon y el recurso de tipos empaquetado ya no tiene lectores. El requisito se reemite corregido a continuación, sin los escenarios que dependían del recurso eliminado.
**Migration**: Ninguna para consumidores: el arranque sin red y el refresco conservan el mismo comportamiento observable. El requisito añadido declara la fuente real de los tipos del arranque.

## ADDED Requirements

### Requirement: Tipos de Pokémon desde la PokeAPI y snapshot empaquetado
El sistema SHALL reconstruir el mapa `id→tipos` en cada refresco desde la PokeAPI invirtiendo los endpoints de tipos (`/type`), ordenando los tipos de cada Pokémon por su `slot`, y SHALL reemplazar el catálogo y el mapa de tipos como una sola unidad solo cuando el refresco completo (listado de Pokémon y tipos) tenga éxito. Los tipos del arranque sin red SHALL salir del snapshot empaquetado de Pokémon, y SHALL incluirse en las respuestas de lista y detalle.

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
- **THEN** las respuestas incluyen los tipos del snapshot empaquetado de Pokémon, sin fallar el arranque

#### Scenario: Id ausente del union de tipos
- **WHEN** un Pokémon del listado no aparece en ningún endpoint de tipos durante el refresco
- **THEN** el refresco tiene éxito y ese Pokémon se sirve con lista de tipos vacía
