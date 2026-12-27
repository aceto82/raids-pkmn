# Spec Delta

## ADDED Requirements

### Requirement: La suite verifica la accesibilidad de las páginas principales con axe
La suite end-to-end SHALL verificar que las páginas principales de la aplicación
no reportan violaciones de accesibilidad de impacto `serious` o `critical`
según axe: la lista de gimnasios, la lista de raids y el formulario de gimnasio.
Las violaciones de impacto `minor` o `moderate` SHALL reportarse pero no SHALL
hacer fallar la prueba.

#### Scenario: Página principal sin violaciones graves
- **WHEN** la suite escanea con axe la lista de gimnasios, la lista de raids y el formulario de gimnasio, ya cargadas y con los datos de prueba presentes
- **THEN** ninguna de las tres páginas reporta violaciones de impacto `serious` o `critical` y el test pasa

#### Scenario: Violación grave detectada
- **WHEN** el escaneo de axe de una página reporta una violación de impacto `serious` o `critical`
- **THEN** el test falla e informa la página, la regla afectada y el elemento responsable

#### Scenario: Violaciones menores no bloquean
- **WHEN** el escaneo de axe de una página reporta únicamente violaciones de impacto `minor` o `moderate`
- **THEN** el test pasa y la salida del test lista esas violaciones como advertencia