# Tasks

## 1. Configuración de environment de producción

- [x] 1.1 Añadir `fileReplacements` en la configuración `production` de `frontend/angular.json`: reemplazar `src/environments/environment.ts` por `src/environments/environment.prod.ts`, de modo que el build de producción use realmente su propio environment (elimina el código muerto y el horneado silencioso de URLs de desarrollo). Verificación: `pnpm build` compila y el bundle de producción refleja `environment.prod.ts`.
- [x] 1.2 Reescribir `frontend/src/environments/environment.prod.ts` como placeholder explícito de producción: `production: true`, `backendUrl: ''` (rutas relativas, same-origin con reverse proxy futuro) y `frontendUrl: ''` (pendiente), con comentario que documenta qué completar al desplegar: orígenes absolutos del frontend y del backend, y su registro en `app.security.allowed-origins` del backend (validado por `ReturnUrlFilter`). Verificación: el archivo compila y los valores son el placeholder acordado.

## 2. Verificación

- [x] 2.1 Build de producción (`pnpm build`) e inspección del bundle generado: verificar que el JavaScript de producción no contiene `http://localhost:8080` ni `http://localhost:4200` horneadas. Verificación: grep sin coincidencias en `dist/`.
- [x] 2.2 Verificar que el flujo de desarrollo no se ve afectado (`environment.ts` intacto, `dev.sh` sin cambios) y que `pnpm lint` y `pnpm format:check` quedan en verde (regla de AGENTS.md antes de commitear cambios del frontend). Verificación: ambos comandos en verde.
