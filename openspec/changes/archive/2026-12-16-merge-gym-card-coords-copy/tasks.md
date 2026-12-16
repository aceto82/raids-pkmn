# Tasks: merge-gym-card-coords-copy

## 1. Implementación

- [x] 1.1 En `gyms.component.ts`, convertir el `meta-item` de coordenadas en botón único de copiado: texto visible de coordenadas + icono `pin_drop`, `title="Copiar coordenadas"`, `aria-label="Copiar coordenadas"`, `(click)="copyCoordinates(gym); $event.stopPropagation()"`; eliminar el botón "Copiar coords".

## 2. Estilos

- [x] 2.1 Ajustar estilos `.gym-meta`: el botón de coordenadas hereda el aspecto muted del meta (color apagado, icono) con hover que aclara el texto y `cursor: pointer`, consistente en tema oscuro y claro.

## 3. Verificación

- [x] 3.1 Ejecutar `ng test` y `ng build`; verificar en navegador (sesión autenticada) que al hacer clic en las coordenadas se copia y muestra el toast sin seleccionar el gimnasio, y capturar ambos temas.