# Proposal

## Why

El frontend no tiene gate de cobertura: `angular.json` no define `coverage` ni umbrales en el builder de tests y, de hecho, la cobertura ni siquiera se puede medir hoy porque falta el provider de Vitest (`@vitest/coverage-v8` o `@vitest/coverage-istanbul`). El backend, en cambio, sí hace cumplir un gate JaCoCo (90% de líneas / 75% de ramas global, 85% en paquetes de dominio) dentro de `mvn test`. Sin un umbral, la cobertura del frontend puede decaer silenciosamente en cada cambio que añada código sin tests.

## What Changes

- Añadir el provider de cobertura de Vitest como `devDependency` del frontend (y actualizar `pnpm-lock.yaml`), para que el builder `@angular/build:unit-test` pueda generar reportes de cobertura.
- Habilitar la cobertura en la configuración de tests de `angular.json` (`coverage: true`) con umbrales globales de cobertura y reporters de salida, de modo que el paso de tests de CI falle cuando la cobertura cae por debajo de los umbrales, sin pasos adicionales en el workflow.
- Fijar los valores iniciales de los umbrales a partir de la cobertura real medida tras instalar el provider (objetivo de partida: 80% de líneas), en lugar de imponerlos a ciegas y partir CI en rojo.
- Añadir a la spec `frontend-ci` un requirement de gate de cobertura con escenarios por encima / por debajo de los umbrales y de evaluación sin pasos extra en CI.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `frontend-ci`: nuevo requirement de gate de cobertura en la ejecución de tests unitarios, evaluado como parte del paso de tests existente.

## Impact

- `frontend/package.json` y `frontend/pnpm-lock.yaml`: nueva `devDependency` de cobertura de Vitest.
- `frontend/angular.json`: opciones de cobertura y umbrales en el target `test`.
- `.github/workflows/frontend-ci.yml`: sin cambios si el gate vive en `angular.json`; solo se tocaría si el design decide un gate exclusivo de CI.
- `openspec/specs/frontend-ci/spec.md`: nuevo requirement (vía delta spec de este change).
- Sin cambios de API, backend ni comportamiento de la aplicación. El único efecto observable es que `pnpm test` (y el CI) puede fallar por cobertura insuficiente, y que los tests unitarios pueden tardar algo más por la instrumentación de cobertura.
