# Spec Delta

## ADDED Requirements

### Requirement: Límite de raids activas no superable bajo concurrencia
El sistema SHALL garantizar que creaciones concurrentes de raids por el
mismo usuario no superen el máximo de 20 raids activas: cuando el conteo
de raids activas ya es 20, toda creación adicional concurrente SHALL
rechazarse con HTTP 409, sin importar la simultaneidad de las peticiones.

#### Scenario: Creaciones concurrentes no superan el límite de raids activas
- **WHEN** un usuario autenticado con 19 raids activas envía dos peticiones
  de creación de raid válidas de forma concurrente
- **THEN** exactamente una de las dos peticiones crea la raid (quedando el
  usuario con 20 raids activas) y la otra se rechaza con HTTP 409, sin
  persistirse

#### Scenario: Creaciones concurrentes de distintos usuarios no se bloquean entre sí
- **WHEN** dos usuarios distintos envían peticiones de creación de raid
  válidas de forma concurrente, cada uno por debajo de su límite
- **THEN** ambas peticiones se aceptan con HTTP 201
