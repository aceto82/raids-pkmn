# Design: alias-imports-with-base-paths

## Contexto

El frontend (`frontend/src`) tiene 88 imports relativos cruzados entre directorios (55×`../../`, 24×`../`, 9×`../../../`) más 53×`./` al propio directorio. La estructura es poco profunda (máx. 3 niveles), pero los `../../` dependentes de la profundidad hacen el código menos legible y frágil al mover archivos. Se introducen aliases de ruta vía tsconfig `paths`. TS es 6.0.3 con `moduleResolution: bundler`; el builder es `@angular/build` (Vite) y los tests corren con karma.

## Decisiones

### D1 — Mapeo de aliases (tres, opción elegida por el usuario)

En `frontend/tsconfig.json`, `compilerOptions.paths`:

```json
"paths": {
  "@app/*":  ["src/app/*"],
  "@comp/*": ["src/app/component/*"],
  "@env/*":  ["src/environments/*"]
}
```

- `@app/*` → módulos de app que **no** son componentes: `models`, `service`, `store`, `assets`.
- `@comp/*` → componentes (`src/app/component/**`), incluyendo sus subcarpetas (`gyms/gym-card`, `raids/raid-card`, `shared/type-pill`).
- `@env/*` → `src/environments/**` (vive fuera de `src/app`, lo importan ~10 services).

### D2 — Sin `baseUrl`

TS 6.0 + `moduleResolution: bundler` resuelven `paths` relativo al archivo `tsconfig.json`, así que **no** se añade `baseUrl`. Evita el side-effect de `baseUrl` (resolver bare-imports contra la raíz, enmascarando paquetes faltantes). Si el builder Vite exigiera `baseUrl` en algún runner, se añade `"baseUrl": "."` como fallback (se verifica en la implementación).

### D3 — Reglas de reescritura de los 88 imports

Para cada import relativo cruzado, se resuelve a su ruta real bajo `src/` y se reescribe con el alias más específico:

| Ruta destino bajo `src/`        | Alias a usar        | Ejemplo                                  |
|---------------------------------|---------------------|------------------------------------------|
| `app/component/**`              | `@comp/**`          | `../../component/gym/gym.component` → `@comp/gym/gym.component` |
| `app/{models,service,store,assets}/**` | `@app/**`   | `../../models/gym` → `@app/models/gym`   |
| `environments/**`               | `@env/**`           | `../../environments/environment` → `@env/environment` |
| mismo directorio (`./...`)      | **se conserva**     | `./raids.component` (no se toca)         |

La reescritura es mecánica (script/codemod sobre `src/**/*.ts`), no manual archivo por archivo.

### D4 — Solapamiento `@app/component` vs `@comp` (característica conocida)

`@app/*` → `src/app/*` también resuelve `@app/component/gym/gym.component` (misma ruta real que `@comp/gym/gym.component`). Ambas formas compilan. **Convención**: los componentes se importan siempre vía `@comp/*`; `@app/component/*` no se usa (aunque resolvería). Se documenta para evitar imports inconsistentes. No es un error, solo una convención a respetar en la reescritura y en el lint opcional.

### D5 — Estrategia de verificación

La reescritura es mecánica y el toolchain caza cualquier omitido o mal mapeado (falla de resolución de módulo):

1. `cd frontend && npx tsc --noEmit` — type-check (filtra los errores de `.spec.ts` por tipos jasmine, según el estado conocido del repo).
2. `npx ng build` — el builder Vite resuelve los aliases; un alias mal mapeado rompe el build.
3. `CHROME_BIN=/usr/bin/chromium npx ng test --watch=false` — suite completa (235 tests) con los aliases resueltos en karma.
4. `pnpm format && pnpm format:check && pnpm lint` — convención de formato/lint del repo.

### D6 — Codificación de la convención (sin delta de spec)

`skip_specs: true`: la convención **no** va a la spec `frontend` (puramente de comportamiento). Se codifica como línea en la regla de convenciones frontend de `AGENTS.md`: "los imports cruzados entre directorios usan los aliases `@app/*`, `@comp/*`, `@env/*` de `tsconfig.json`; los imports al propio directorio (`./`) se conservan".

**Enforcement (decidido al aplicar)**: la regla del plugin `import/no-relative-parent-imports` (eslint-plugin-import + eslint-import-resolver-typescript) resultó **incompatible** con la convención: la regla mira la ubicación *resuelta* del import (no el specifier), así que marca todo import que resuelve a un directorio padre —incluidos los aliases legítimos `@app/...` (88 falsos positivos en el codebase real). Se descartó el plugin (y sus deps) y se implementó una **regla local sintáctica** `local/no-relative-parent-imports` en `eslint.config.js`: marca el specifier `../` en `import`/`export ... from` y permite `./`, aliases y packages. Sin dependencias externas; verificación con probe (marca `../`, permite `./`/alias/package) + codebase real en verde.

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Import omitido o mal mapeado en la reescritura | `tsc`/`ng build`/`ng test` fallan en resolución de módulo (D5); reescritura mecánica + verificación |
| Conflicto del alias `@/*`-like con packages scoped | No aplica: los aliases son `@app/`, `@comp/`, `@env/` (con slash), distintos de `@angular/`, `@ngrx/` |
| El builder Vite no resuelva `paths` sin `baseUrl` | Fallback `"baseUrl": "."` (D2); se verifica en el primer build |
| Imports inconsistentes `@app/component` vs `@comp` | Convención documentada (D4) + regla de lint opcional (D6) |
| Ruptura de formato/lint tras la reescritura | `pnpm format` + `pnpm lint` al final (D5.4) |