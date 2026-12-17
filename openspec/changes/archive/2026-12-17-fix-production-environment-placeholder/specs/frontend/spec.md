## ADDED Requirements

### Requirement: Configuración de entorno del build de producción
El build de producción del frontend SHALL usar su propia configuración de environment,
distinta de la de desarrollo, y el artefacto generado SHALL reflejar esa configuración
sin incluir URLs de desarrollo (localhost) horneadas. Mientras no exista un servidor de
producción, dicha configuración SHALL ser un placeholder explícito y documentado: llamadas
a la API como rutas relativas (mismo origen) y URL del frontend pendiente de completar
al desplegar.

#### Scenario: El build de producción usa su propio environment
- **WHEN** se construye el frontend en modo producción
- **THEN** el bundle generado refleja la configuración de environment de producción y no la de desarrollo

#### Scenario: Sin URLs de desarrollo horneadas en el artefacto
- **WHEN** se inspecciona el JavaScript generado por el build de producción
- **THEN** no contiene las URLs de desarrollo (ni `localhost:8080` ni `localhost:4200`)

#### Scenario: Llamadas a la API same-origin bajo el placeholder de producción
- **WHEN** la aplicación construida en modo producción realiza llamadas a la API
- **THEN** las URLs se resuelven como rutas relativas sobre el mismo origen, sin ningún origen absoluto de desarrollo
