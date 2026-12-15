# Tasks

## 1. Favicon

- [x] 1.1 Crear `frontend/public/favicon.svg` con las letras "RP" y enlazarlo con `<link rel="icon">` en `index.html`; verificar con `ng build` y cargando la app que no hay error 404 de favicon en consola

## 2. Warning de formulario reactivo

- [x] 2.1 Quitar el atributo `[disabled]` del input con `formControl` en `pokemon-search.component.ts` y gestionar el estado deshabilitado del control programáticamente (`searchControl.disable()/enable()`); verificar en consola que el warning "disabled attribute with reactive form directive" desaparece

## 3. Mapa de OpenStreetMap

- [x] 3.1 Cambiar el computed `mapUrl` en `gym.component.ts` al endpoint `https://www.openstreetmap.org/export/embed.html` con `bbox` (alrededor de las coordenadas del gimnasio), `layer=mapnik` y `marker=lat,lon`; verificar con el usuario de pruebas de Keycloak (credenciales fuera de los artifacts) que el mapa se muestra sin errores de CSP en la consola

## 4. Verificación integral

- [x] 4.1 Ejecutar `ng build` y la suite de tests (`ng test`) sin errores; verificar manualmente en la app que los tres problemas (favicon 404, warning de disabled, iframe bloqueado) han desaparecido