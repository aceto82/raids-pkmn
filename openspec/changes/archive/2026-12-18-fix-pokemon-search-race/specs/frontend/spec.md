# Spec Delta

## ADDED Requirements

### Requirement: Consistencia de la búsqueda de Pokémon
La búsqueda de Pokémon por nombre SHALL mostrar exclusivamente los resultados de la última consulta enviada: una respuesta de una consulta anterior nunca SHALL sobrescribir los resultados de una consulta más reciente. El componente SHALL liberar sus suscripciones a servicios cuando se destruya, sin emitir resultados ni eventos posteriores a la destrucción.

#### Scenario: Respuesta vieja no sobrescribe a la nueva
- **GIVEN** el usuario escribe un término de búsqueda y se envía una consulta
- **WHEN** el usuario escribe un segundo término y la respuesta de la primera consulta llega después que la del segundo
- **THEN** los resultados mostrados corresponden a la segunda consulta y no a la primera

#### Scenario: Sin suscripciones huérfanas tras la destrucción
- **GIVEN** el componente de búsqueda está en uso con una consulta pendiente
- **WHEN** el componente se destruye antes de que llegue la respuesta
- **THEN** no se actualiza ningún estado ni se emite ningún evento por esa respuesta