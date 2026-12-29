# Spec Delta

## ADDED Requirements

### Requirement: Gate de cobertura en la ejecución de tests unitarios
La ejecución de la suite de tests unitarios del frontend SHALL generar un reporte de cobertura y hacer cumplir un umbral global de cobertura de líneas de al menos 80% sobre el código medido. Una ejecución por debajo del umbral SHALL fallar, de modo que la cobertura no decaiga silenciosamente. El umbral SHALL aplicarse de forma global (no por archivo) y SHALL evaluarse dentro de la misma ejecución de tests, sin pasos adicionales en el workflow de CI ni en la invocación local de tests.

#### Scenario: Cobertura por encima del umbral
- **WHEN** un desarrollador ejecuta la suite de tests unitarios completa y la cobertura global de líneas alcanza o supera el 80%
- **THEN** la ejecución completa pasa, incluido el gate de cobertura

#### Scenario: Cobertura por debajo del umbral
- **WHEN** un cambio reduce la cobertura global de líneas por debajo del 80%
- **THEN** la ejecución de tests falla, reportando el umbral incumplido

#### Scenario: Gate en CI sin pasos extra
- **WHEN** el workflow de CI ejecuta el paso de tests unitarios sobre un push o pull request
- **THEN** el gate de cobertura se evalúa como parte de esa ejecución y un incumplimiento reporta el workflow como fallido
