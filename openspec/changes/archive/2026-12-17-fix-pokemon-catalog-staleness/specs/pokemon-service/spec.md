# Spec Delta

## ADDED Requirements

### Requirement: Propagación del catálogo refrescado
El sistema SHALL servir el catálogo de Pokémon refrescado desde la PokeAPI a todos sus consumidores (búsqueda y detalle de Pokémon, y resolución de los sprites de los jefes de las raids) sin requerir el reinicio de la aplicación.

#### Scenario: Consumidores sirven el catálogo refrescado
- **WHEN** el refresco asíncrono reemplaza de forma atómica el catálogo en memoria tras el arranque
- **THEN** la búsqueda, el detalle de Pokémon y la resolución de sprites de raids sirven el catálogo refrescado sin que sea necesario reiniciar la aplicación