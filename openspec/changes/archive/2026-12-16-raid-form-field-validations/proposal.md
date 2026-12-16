# Proposal

## Why

Los campos "Ronda" y "Cantidad confirmados" del formulario de la raid no tienen validaciones: aceptan cualquier valor (incluidos 0, valores negativos o texto pegado) y arrancan en 0, lo que permite generar textos con datos incoherentes (ronda 99, confirmados -3, "abc"). Se necesitan valores por defecto útiles y límites sensatos para que el texto generado sea siempre coherente.

## What Changes

- El campo **Ronda** pasa a tener valor por defecto **1**, rango válido **1–6**, y no admite texto ni letras (el valor debe ser un número entero dentro del rango).
- El campo **Cantidad confirmados** pasa a tener valor por defecto **1**, rango válido **1–20**, y no admite texto ni letras.
- El valor 0 (o vacío) deja de ser admisible en ambos campos: nunca pueden quedar sin valor numérico válido.
- Como consecuencia, las líneas "Ronda:" y "Confirmados:" del texto generado **siempre** están presentes (ya no se pueden omitir poniendo 0). El formateo condicional del `FormatService` se mantiene como red defensiva.
- Se muestran mensajes de error en el formulario cuando el valor está fuera de rango o no es numérico.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`: el requirement "Formulario de la raid" incorpora las validaciones de ronda (1–6, default 1) y cantidad confirmados (1–20, default 1), con rechazo de texto. El requirement "Generar texto formateado de la raid" se ajusta: las líneas de ronda y confirmados siempre se incluyen; solo clima y URL mapa siguen siendo opcionales.

## Impact

- `frontend/src/app/component/gym/gym.component.ts`: controles `roundControl` y `confirmedControl` (default, validators, plantillas con `min`/`max` y mensajes de error).
- `frontend/src/app/service/format.service.ts`: sin cambios de comportamiento obligatorio (la lógica condicional `> 0` se conserva como defensa).
- Tests: `format.service.spec.ts` y, si existe cobertura de componente, `gym.component.spec.ts`.
- Sin impacto en backend ni en la API.