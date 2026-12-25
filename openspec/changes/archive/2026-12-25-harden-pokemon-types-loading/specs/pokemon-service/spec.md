# Spec Delta

## MODIFIED Requirements

### Requirement: Tipos de Pokémon desde mapeo estático
El sistema SHALL incorporar los tipos de cada Pokémon a partir de un mapeo estático `id→tipos` empaquetado como recurso de la aplicación y SHALL incluirlos en las respuestas de lista y detalle. El snapshot de fallback empaquetado SHALL incluir igualmente los tipos.

#### Scenario: Tipos en el detalle
- **WHEN** un usuario autenticado consulta GET `/api/v1/pokemons/1`
- **THEN** la respuesta incluye los tipos de Bulbasaur como lista de cadenas (`grass` y `poison`)

#### Scenario: Fallback sin PokeAPI incluye tipos
- **WHEN** la aplicación arranca sin PokeAPI disponible y se consulta la lista o el detalle de un Pokémon
- **THEN** las respuestas incluyen los tipos desde el snapshot empaquetado, sin fallar el arranque

#### Scenario: Claves no numéricas en el recurso de tipos
- **WHEN** el recurso de tipos empaquetado contiene claves no numéricas junto a claves válidas
- **THEN** la aplicación arranca sin fallar, descarta las claves no numéricas y conserva los tipos de las claves válidas

#### Scenario: Recurso de tipos ausente o ilegible
- **WHEN** el recurso de tipos empaquetado no está disponible o no puede leerse
- **THEN** la aplicación arranca sin fallar y los Pokémon quedan sin tipos, igual que el comportamiento actual
