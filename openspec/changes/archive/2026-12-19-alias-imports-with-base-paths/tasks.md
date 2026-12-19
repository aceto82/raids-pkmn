# Tasks: alias-imports-with-base-paths

## 1. Configurar aliases

- [x] 1.1 `frontend/tsconfig.json`: añadir `compilerOptions.paths` con `@app/*` → `src/app/*`, `@comp/*` → `src/app/component/*`, `@env/*` → `src/environments/*`, **sin** `baseUrl` (design D1/D2).

## 2. Reescribir imports

- [x] 2.1 Reescritura mecánica de los 88 imports relativos cruzados en `src/**/*.ts` según las reglas de D3: `app/component/**` → `@comp/**`, `app/{models,service,store,assets}/**` → `@app/**`, `environments/**` → `@env/**`. Los imports `./` al propio directorio se conservan. Los componentes se importan siempre vía `@comp` (D4, no `@app/component`).

## 3. Codificar la convención

- [x] 3.1 Añadir una línea a la regla de convenciones frontend de `AGENTS.md`: los imports cruzados entre directorios usan los aliases `@app/*`, `@comp/*`, `@env/*` de `tsconfig.json`; los imports al propio directorio (`./`) se conservan (design D6).
- [x] 3.2 Regla de lint que prohíbe imports `../` cruzados. La regla del plugin (`import/no-relative-parent-imports` de eslint-plugin-import + eslint-import-resolver-typescript) resultó **incompatible**: mira la ubicación *resuelta* y marca los imports alias legítimos (88 falsos positivos en el codebase real). Se implementó una **regla local sintáctica** (`local/no-relative-parent-imports` en `eslint.config.js`) que marca el specifier `../` (import/export) y permite `./`, aliases y packages; sin dependencias (design D6).

## 4. Verificación

- [x] 4.1 `cd frontend && npx tsc --noEmit` en verde (filtrando los errores de tipos jasmine de `.spec.ts`, según el estado conocido del repo).
- [x] 4.2 `npx ng build` OK (el builder Vite resuelve los aliases; un alias mal mapeado rompe el build).
- [x] 4.3 `CHROME_BIN=/usr/bin/chromium npx ng test --watch=false` — suite completa (235 tests) en verde con los aliases resueltos en karma.
- [x] 4.4 `pnpm format && pnpm format:check && pnpm lint` en verde.