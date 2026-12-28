# Spec Delta

## ADDED Requirements

### Requirement: Uso de `effect()` limitado a side-effects y excepciones documentadas
El frontend SHALL derivar el estado con `computed`/`linkedSignal` y SHALL reservar `effect()` para side-effects que no pueden expresarse como derivación. Solo son excepciones aceptadas: emitir un `output()` cuando un recurso async (`httpResource`) resuelve o falla; escribir un `FormGroup` imperativo (`patchValue`) desde una señal; y sincronizar `httpResource → store` cuando el store admite además mutaciones imperativas (eventos SSE, actualizaciones optimistas con rollback, restauración de cache) que una derivación sobrescribiría. Cada sitio que use `effect()` por alguna de estas excepciones SHALL dejarlo constancia en un comentario que lo vincule a esta regla.

#### Scenario: Derivación preferida sobre `effect()`
- **WHEN** un valor puede calcularse a partir de señales sin tocar APIs imperativas
- **THEN** se expresa como `computed`/`linkedSignal` y no se usa `effect()`

#### Scenario: Emisión de detalle resuelto
- **WHEN** un componente hijo resuelve el detalle de un recurso async tras una selección del usuario
- **THEN** el detalle (o `null` si falla) se emite al padre con un `effect()` documentado como excepción

#### Scenario: Relleno de formulario desde una señal
- **WHEN** un recurso async aporta los datos de un gimnasio en edición
- **THEN** el `FormGroup` se rellena con `patchValue` desde un `effect()` documentado como excepción

#### Scenario: Store con mutaciones imperativas
- **WHEN** un store recibe respuestas de `httpResource` y además mutaciones imperativas de SSE, optimistas o de restauración de cache
- **THEN** la sincronización desde el recurso se hace con un `effect()` documentado como excepción, sin reemplazar el store por una derivación

#### Scenario: Nuevo uso de `effect()` sin encaje
- **WHEN** un `effect()` no encaja en ninguna de las excepciones anteriores
- **THEN** se refactoriza a derivación reactiva o se justifica y documenta antes de aceptarlo
