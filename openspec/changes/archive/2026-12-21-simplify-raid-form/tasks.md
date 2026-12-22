# Tasks

## 1. Placeholder de la card del jefe

- [x] 1.1 Reemplazar el `@else` de la card del jefe en `raid-form.component.html` por un placeholder con la misma estructura de dos zonas que la card con jefe: zona izquierda con `N°---` y el mensaje "Selecciona un jefe de incursión", y panel lateral neutro con el icono `pest_control` centrado, sin toggles. Verificar que sin jefe seleccionado el template renderiza ambas zonas y que al seleccionar un jefe vuelve la card con datos.
- [x] 1.2 Ajustar los estilos del placeholder en `raid-form.component.scss` reutilizando `.boss-info`/`.boss-panel` (mismo fondo neutro y altura que la card con jefe) y eliminar las reglas de `.boss-empty`/`.boss-empty-icon` si quedan sin uso. Verificar con la suite del componente que no hay regresión de layout en móvil (la media query de apilado sigue aplicando).

## 2. Retirar la generación del formulario y el checkbox de mapa

- [x] 2.1 Eliminar de `raid-form.component.ts` el método `generate()`, la señal `generatedText`, las inyecciones de `FormatService` y `Clipboard`, y de `raid-form.component.html`/`raid-form.component.scss` el bloque de texto generado (`.generated`). Verificar que el componente compila sin referencias a `generate`, `generatedText` ni `FormatService`.
- [x] 2.2 Eliminar el checkbox "URL mapa": `mapUrlControl` y su entrada en el `form group` en `raid-form.component.ts` y el `<mat-checkbox>` en `raid-form.component.html`. Verificar que el formulario ya no contiene el control y que `RaidFormData` y `FormatService` quedan intactos.

## 3. Botón principal "Crear raid" con ngSubmit

- [x] 3.1 Convertir el envío a `(ngSubmit)` en el `<form>` de `raid-form.component.html` y dejar un único botón `type="submit"`, `mat-flat-button` primary, con etiqueta "Crear raid" y clase `create-button`. Verificar que no queda ningún botón con `(click)` ni la clase `publish-button`.
- [x] 3.2 Renombrar `publish()` a `createRaid()`, `publishing` a `creating` y la clase `publish-button` a `create-button` en `raid-form.component.ts`; el manejador de envío marca todos los campos como tocados y retorna si el formulario es inválido, y en caso contrario ejecuta la creación actual (construcción de `RaidCreateRequest`, `finalize` para resetear el estado y navegación a `/raids`). Verificar que la petición sigue enviando el mismo payload y que el botón se rehabilita tras éxito y tras error.

## 4. Tests del formulario

- [x] 4.1 Retirar de `raid-form.component.spec.ts` los tests de `generate()` y de los botones "Generar formato" y "URL mapa", y sustituir las aserciones de deshabilitado de "Generar formato"/"Publicar raid" por las del botón "Crear raid". Verificar que la suite no contiene referencias a `generate`, `generatedText`, `mapUrlControl` ni `publish-button`.
- [x] 4.2 Añadir/actualizar tests para: placeholder espejo sin jefe (ambas zonas, sin toggles), envío inválido por `ngSubmit` marca todos los campos como tocados, creación válida llama a `RaidsService.createRaid` y navega a `/raids`, y error del backend muestra el aviso sin navegar. Verificar que `pnpm test` en `frontend/` pasa en verde.

## 5. Verificación

- [x] 5.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde.
- [x] 5.2 Ejecutar `openspec validate --change "simplify-raid-form" --strict` y verificar que el cambio valida sin errores ni avisos.
