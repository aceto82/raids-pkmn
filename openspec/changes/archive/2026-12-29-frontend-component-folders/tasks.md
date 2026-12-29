# Tasks

## 1. Componentes hijos

- [x] 1.1 Mover `gym-map-picker` (`.ts`, `.html`, `.scss`, `.spec.ts`) con `git mv` a `features/gyms/gym-form/gym-map-picker/` y cambiar el import de `gym-form.component.ts` a `@features/gyms/gym-form/gym-map-picker/gym-map-picker.component`; verificar que no queden referencias a `./gym-map-picker.component`.
- [x] 1.2 Mover `raid-map-modal` (`.ts`, `.html`, `.scss`, `.spec.ts`) con `git mv` a `features/raids/raid-map-modal/` y cambiar el import de `raids.component.ts` a `@features/raids/raid-map-modal/raid-map-modal.component`; verificar que no queden referencias a `./raid-map-modal.component`.

## 2. Externalización de gym-map-embed

- [x] 2.1 Crear `shared/ui/gym-map-embed/gym-map-embed.component.html` y `.scss` con el contenido inline actual de `gym-map-embed.component.ts` y cambiar el decorador a `templateUrl`/`styleUrl`; verificar que el componente ya no tenga `template:` ni `styles:` inline.

## 3. Verificación

- [x] 3.1 Confirmar con grep que ningún `loadComponent` apunta a los archivos movidos y que no quedan referencias a las rutas antiguas de los tres componentes.
- [x] 3.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos queden en verde.
- [x] 3.3 Ejecutar la suite de tests del frontend y verificar que pase completa.
