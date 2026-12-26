# api-documentation Specification

## Purpose

Publica la documentación OpenAPI de la API del backend para que el contrato
(endpoint, métodos, cuerpos de petición y respuesta, y forma de error) quede
descubrible y navegable sin leer el código fuente, manteniendo la API misma
protegida por autenticación.

## Requirements

### Requirement: Documentación OpenAPI publicada
El sistema SHALL publicar la documentación OpenAPI de la API generada desde los
controllers y tipos de la aplicación: el documento JSON en `/v3/api-docs` y una
interfaz de exploración en `/swagger-ui`. El documento SHALL describir los
endpoints de la API, sus métodos, los cuerpos de petición y respuesta, y la
forma estándar de error.

#### Scenario: Documento JSON de la API
- **WHEN** un cliente solicita `GET /v3/api-docs`
- **THEN** la respuesta es el documento OpenAPI en JSON que describe los endpoints de la API

#### Scenario: Interfaz de exploración
- **WHEN** un usuario abre la interfaz de documentación en `/swagger-ui`
- **THEN** puede navegar los endpoints y sus operaciones descritos en el documento

### Requirement: Documentación accesible sin autenticación
Los endpoints de documentación (`/v3/api-docs` y `/swagger-ui`) SHALL ser
accesibles sin autenticación, mientras que los endpoints de la API (`/api/**`)
SHALL seguir requiriendo autenticación.

#### Scenario: Documentación sin sesión
- **WHEN** un cliente sin sesión autenticada solicita `/v3/api-docs` o `/swagger-ui`
- **THEN** la documentación se sirve sin redirigir al inicio de sesión

#### Scenario: API sigue protegida
- **WHEN** un cliente sin sesión autenticada solicita un endpoint de `/api/**`
- **THEN** la petición se rechaza o redirige al flujo de autenticación, igual que antes de publicar la documentación
