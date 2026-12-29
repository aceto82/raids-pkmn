# Design

## Context

Ver `proposal.md` (Why/What). Estado actual verificado en exploración: 19 de 21 componentes ya externalizados; solo `gym-map-picker` (dentro de `gym-form/`) y `raid-map-modal` (raíz de `features/raids/`) carecen de carpeta propia, y `shared/ui/gym-map-embed` es el único de `shared/ui` inline y sin carpeta. Ambos hijos son importados únicamente por su padre con ruta relativa `./`.

## Goals / Non-Goals

**Goals:**

- Un componente = una carpeta, para los tres componentes en alcance.
- Imports entre carpetas con los aliases de `tsconfig.json` (`@features/...`), según `AGENTS.md`; los imports al propio directorio se conservan con `./`.

**Non-Goals:**

- Mover componentes de ruta de la raíz de las features ni agrupar artefactos por tipo (`services/`, `guards/`, `stores/`).
- Cambiar comportamiento, rutas, selectores ni APIs de los componentes.
- Externalizar `shell/app.component` (25 líneas).

## Decisions

- **Mover con `git mv`**: preserva el historial de cada archivo y el diff queda como renames puros.
- **Import del hijo con alias `@features/...`**: al pasar de mismo directorio (`./gym-map-picker.component`) a carpeta hermana, el import deja de ser "al propio directorio"; `AGENTS.md` exige alias para imports cruzados entre directorios. Alternativa descartada: `../gym-map-picker/gym-map-picker.component` (ruta relativa ascendente, prohibida por convención).
- **Externalizar `gym-map-embed` con `templateUrl`/`styleUrl`**: espejo de los otros 4 componentes de `shared/ui/`. El contenido inline actual (un `<iframe>` y `:host` + `iframe`) se traslada sin cambios.
- **`loadComponent` sin cambios**: los componentes de ruta (`gyms`, `raids`, `raid-form`, `user-profile`) no se mueven; se verifica con grep antes de cerrar.

## Risks / Trade-offs

- [Import roto tras el movimiento] → Mitigación: `pnpm lint` y la suite de tests (que importan los componentes por ruta) detectan cualquier import sin resolver; verificar con `grep -rn` las rutas antiguas.
- [Pérdida de historial si se mueve sin `git mv`] → Mitigación: usar `git mv` para los cuatro archivos de cada componente.
