# frontend-ci Specification

## MODIFIED Requirements

### Requirement: Los tests unitarios corren headless sin configuración adicional del proyecto
El workflow SHALL ejecutar la suite de tests unitarios del frontend como una única ejecución supervisada (watch desactivado) en un solo proceso Node sobre un DOM emulado (`jsdom`), sin aprovisionar ningún browser: el workflow SHALL NOT descargar Chrome ni cablear `CHROME_BIN`, ni exigir cambios en la configuración de tests del proyecto más allá del builder de tests de `angular.json`.

#### Scenario: Suite en un runner limpio
- **WHEN** el workflow ejecuta los tests en un runner sin navegador instalado previamente
- **THEN** la suite se ejecuta completa en un solo proceso Node sobre `jsdom`, sin descargar ni usar ningún browser

#### Scenario: Ejecución supervisada
- **WHEN** el paso de tests se ejecuta en CI
- **THEN** la suite corre una única vez y el paso termina con un código de salida (no queda en modo watch ni bloquea el run)

#### Scenario: Suite fallida
- **WHEN** algún test unitario falla en CI
- **THEN** el workflow reporta estado fallido (rojo) en el push o PR correspondiente
