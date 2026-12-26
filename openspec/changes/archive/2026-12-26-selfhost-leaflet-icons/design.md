# Design

## Context

Ver `proposal.md` (motivo) y la delta de `frontend` (comportamiento exigido). El estado actual: `frontend/src/app/shared/utils/leaflet.ts` define `MARKER_ICON_URL` y `MARKER_SHADOW_URL` apuntando a `https://unpkg.com/leaflet@1.9.4/dist/images/...`, consumidas únicamente por `defaultIcon()`, que usan `gym-map-picker` y `nearby-gyms-map`. Las imágenes fuente ya existen en `node_modules/leaflet/dist/images/` (versión `^1.9.4` de `package.json`). El build ya auto-hospeda `leaflet.css` y las fuentes desde `node_modules` vía `angular.json`; `<base href="/">` está fijado y `public/` solo contiene `favicon.svg`. El repo no versiona binarios ni importa assets desde TS.

## Goals / Non-Goals

**Goals:**

- Eliminar toda petición a `unpkg` (o cualquier CDN) para las imágenes de marcador, en ambos mapas.
- Que la versión servida de los PNG siga automáticamente a la de la dependencia `leaflet` instalada.
- Mantener la apariencia de los marcadores (pin estándar, `iconSize` 25×41, ancla 12,41) sin tocar los componentes consumidores.

**Non-Goals:**

- Tiles de OpenStreetMap: siguen siendo remotos; auto-hospedarlos es otro problema (volumen, atribución, caché).
- Variante retina `marker-icon-2x.png` / `iconRetinaUrl`: el icono actual no la usa; paridad exacta con lo que hay.
- `layers*.png` del control de capas: los resuelve el `leaflet.css` empaquetado, no `defaultIcon()`.

## Decisions

### 1. Entrada de `assets` desde `node_modules` en vez de copiar a `public/`

Copiar los PNG a `frontend/public/leaflet/` cumpliría el requisito, pero introduciría el primer binario versionado del repo y un paso manual de sincronización al actualizar Leaflet (la URL actual ya arrastra ese riesgo: pin `1.9.4` en la URL frente a `^1.9.4` en `package.json`).

En su lugar, una entrada de `assets` en `angular.json` con `input: "node_modules/leaflet/dist/images"`, `glob: "marker-*.png"` y `output: "leaflet"` copia los archivos en el build, servidos en `/leaflet/marker-icon.png` y `/leaflet/marker-shadow.png`. Sigue el precedente de `leaflet.css` y las fuentes, y nunca deriva de la dependencia. El `glob` limitado a `marker-*` evita arrastrar `layers*.png` innecesariamente.

### 2. Rutas absolutas desde la raíz

Las constantes pasan a `'/leaflet/marker-icon.png'` y `'/leaflet/marker-shadow.png'`. Con `<base href="/">` y rutas SPA, la forma absoluta resuelve igual desde cualquier ruta y no depende de la ruta actual del documento.

### 3. Test sobre `defaultIcon()` con un stub mínimo de Leaflet

`defaultIcon(L)` solo usa `L.icon(...)`; el test puede pasar un stub `{ icon: vi.fn((opts) => opts) }` y afirmar que `iconUrl`/`shadowUrl` son rutas locales que empiezan por `/leaflet/` y no contienen `unpkg` ni `http`. No hace falta montar Leaflet real para este comportamiento, y el test protege contra regresiones al CDN.

## Risks / Trade-offs

- [El `glob` `marker-*.png` copia también `marker-icon-2x.png`, que no se referencia] → Inofensivo (un archivo de ~6 KB sin uso en runtime); si se quiere exactitud, restringir el glob a los dos nombres. Se decide al implementar y se documenta en el código si se restringe.
- [Servir desde `node_modules` exige que el build corra tras `pnpm install`] → Ya es así para todo el proyecto (CSS y fuentes dependen de `node_modules`); no añade una precondición nueva.
- [Si el despliegue cambia de `<base href="/">` a un subpath] → Las rutas absolutas dejarían de resolver; mitigación: usar rutas relativas al base o `document.baseURI` si algún día se despliega bajo subpath. Hoy no aplica.

## Migration Plan

No hay migración de datos ni despliegue especial: el cambio es solo de frontend y se publica con el build normal. Rollback: revertir el commit (las URLs vuelven a `unpkg`); no hay estado persistido afectado.
