# Spec Delta

## ADDED Requirements

### Requirement: La suite verifica la operabilidad por teclado de los flujos principales
La suite end-to-end SHALL verificar que las acciones principales de la
aplicación son operables usando solo el teclado: seleccionar un gimnasio
desde su botón "Seleccionar", abrir el modal de mapa de una raid desde su
botón "Ver mapa", navegar al inicio desde la marca del header y mostrar el
nombre de un gimnasio desde el marcador del mapa de cercanía. El clic en el
cuerpo de las tarjetas de gimnasio o de raid NO SHALL ejecutar esas acciones.

#### Scenario: Selección de gimnasio por teclado
- **WHEN** la suite enfoca el botón "Seleccionar" de una tarjeta de gimnasio y pulsa Enter
- **THEN** la app navega al formulario con ese gimnasio cargado

#### Scenario: Modal de mapa por teclado
- **WHEN** la suite enfoca el botón "Ver mapa" de una tarjeta de raid y pulsa Enter
- **THEN** se abre el modal de mapa centrado en el gimnasio de la raid

#### Scenario: Navegación al inicio por teclado desde la marca
- **WHEN** la suite enfoca la marca del header y pulsa Enter
- **THEN** la app navega a la pantalla de inicio

#### Scenario: Nombre del gimnasio por teclado en el marcador
- **WHEN** la suite enfoca el marcador de un gimnasio en el mapa de cercanía y pulsa Enter
- **THEN** se muestra el nombre de ese gimnasio

#### Scenario: El clic en el cuerpo de una tarjeta no ejecuta la acción
- **WHEN** la suite hace clic en el cuerpo de una tarjeta de gimnasio o de una tarjeta de raid
- **THEN** no se selecciona el gimnasio ni se abre el modal de mapa
