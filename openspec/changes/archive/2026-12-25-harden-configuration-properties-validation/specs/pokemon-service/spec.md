# Spec Delta

## ADDED Requirements

### Requirement: Configuración del catálogo validada al arrancar
El sistema SHALL validar la configuración del catálogo de Pokémon al arrancar y SHALL fallar el arranque si falta o es inválida alguna clave obligatoria (endpoint de la PokeAPI, tamaño de página, timeouts, intervalo y backoff de refresco, número de intentos o recurso del snapshot).

#### Scenario: Arranque con configuración del catálogo ausente o incompleta
- **WHEN** la aplicación arranca sin el endpoint de la PokeAPI, sin el recurso del snapshot o sin alguno de los timeouts de refresco
- **THEN** el arranque falla con un error de configuración visible, en vez de degradar en silencio o fallar aguas abajo

#### Scenario: Arranque con valores numéricos inválidos
- **WHEN** la aplicación arranca con tamaño de página, número de intentos o timeouts no positivos
- **THEN** el arranque falla con un error de configuración visible

#### Scenario: Arranque con configuración del catálogo válida
- **WHEN** la aplicación arranca con toda la configuración del catálogo presente y válida
- **THEN** el arranque tiene éxito y el catálogo se carga desde el snapshot empaquetado como hasta ahora
