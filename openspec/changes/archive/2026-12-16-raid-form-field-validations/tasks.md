# Tasks

## 1. Validaciones de ronda y confirmados

- [x] 1.1 En `frontend/src/app/component/gym/gym.component.ts`, actualizar `roundControl` a `new FormControl(1, [Validators.required, Validators.min(1), Validators.max(6)])` y `confirmedControl` a `new FormControl(1, [Validators.required, Validators.min(1), Validators.max(20)])`, agregando un validator que rechace valores no numéricos (texto pegado); verificar con `npm test` (o `ng test`) que el build y los tests existentes pasan
- [x] 1.2 En el template de `gym.component.ts`, actualizar los inputs de ronda y confirmados (`min="1"`/`max="6"` y `min="1"`/`max="20"`), agregar `mat-error` con mensajes para min/max y valor no numérico; verificar manualmente que al abrir el formulario los campos muestran 1, que escribir 0/7/21 o texto marca el campo como inválido y deshabilita "Generar formato", y que pegar texto también lo invalida

## 2. Pruebas

- [x] 2.1 Agregar (o ampliar) `frontend/src/app/component/gym/gym.component.spec.ts` cubriendo: valores por defecto 1 en ronda y confirmados, invalidez por debajo de 1, por encima del máximo (7 y 21 respectivamente) y por valor no numérico (pegado), con el botón "Generar formato" deshabilitado en cada caso; verificar que la suite de tests del componente pasa
- [x] 2.2 Verificar en `format.service.spec.ts` que los escenarios de formateo con ronda y confirmados presentes siguen pasando (el servicio no cambia, solo se confirma la cobertura de las líneas "Ronda:" y "Confirmados:"); ejecutar la suite completa de frontend y confirmar que pasa

## 3. Verificación final

- [x] 3.1 Levantar la app (`ng serve` + backend si aplica), completar un flujo real de creación de raid con los valores por defecto y confirmar que el texto copiado incluye "Ronda: 1" y "Confirmados: 1", y que los límites 6/20 y el rechazo de texto se comportan como define el spec delta