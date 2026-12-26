# Spec Delta

## ADDED Requirements

### Requirement: Límite diario de gimnasios no superable bajo concurrencia
El sistema SHALL garantizar que creaciones concurrentes de gimnasios por el
mismo usuario no superen el máximo de 20 gimnasios en el día calendario
`America/Bogota`: cuando el conteo de creaciones del día ya es 20, toda
creación adicional concurrente SHALL rechazarse con HTTP 429, sin importar
la simultaneidad de las peticiones.

#### Scenario: Creaciones concurrentes no superan el límite diario de gimnasios
- **WHEN** un usuario autenticado que creó 19 gimnasios hoy (`America/Bogota`)
  envía dos peticiones de creación de gimnasio válidas de forma concurrente
- **THEN** exactamente una de las dos peticiones crea el gimnasio (quedando
  el usuario con 20 creaciones en el día) y la otra se rechaza con HTTP 429,
  sin crearse

#### Scenario: Creaciones concurrentes de distintos usuarios no se bloquean entre sí
- **WHEN** dos usuarios distintos envían peticiones de creación de gimnasio
  válidas de forma concurrente, cada uno por debajo de su límite diario
- **THEN** ambas peticiones se aceptan con HTTP 201
