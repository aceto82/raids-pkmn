# Spec Delta

## MODIFIED Requirements

### Requirement: Mostrar el gimnasio en el formulario
El sistema SHALL mostrar en el formulario el nombre del gimnasio, su dirección y un mapa centrado en sus coordenadas, incrustado mediante el endpoint de embedding de OpenStreetMap (`export/embed.html`), ya que la página principal de OpenStreetMap bloquea el framing con la CSP `frame-ancestors 'self'`.

#### Scenario: Mapa centrado en el gimnasio
- **WHEN** el usuario abre el formulario con un gimnasio seleccionado
- **THEN** el formulario muestra un mapa centrado en las coordenadas del gimnasio cargado desde el endpoint de embedding de OpenStreetMap, sin errores de Content Security Policy en la consola

## ADDED Requirements

### Requirement: Favicon de la aplicación
La aplicación SHALL servir un favicon SVG con las iniciales "RP" para evitar el error 404 del favicon y mostrar la identidad de la app en la pestaña del navegador.

#### Scenario: Favicon servido sin error
- **WHEN** el navegador carga la aplicación
- **THEN** se sirve el favicon SVG desde `public/` y la consola no registra un error 404 de favicon