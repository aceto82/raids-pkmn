# production-deployment Specification

## Purpose

Permitir desplegar la aplicación completa (backend, frontend y Keycloak) en
contenedores same-origin tras nginx, de forma reproducible y sin pasos
manuales, con los Dockerfiles validados en CI.

## Requirements

### Requirement: Imagen del backend ejecutable y endurecida

El repositorio SHALL proporcionar un Dockerfile del backend que compile el
fat jar en una etapa de build y lo ejecute en una imagen JRE 21, con usuario
no root y healthcheck sobre el endpoint de salud de Actuator.

#### Scenario: Build y arranque de la imagen del backend

- **WHEN** se construye la imagen del backend y se arranca con las variables
  de entorno de la base de datos y de Keycloak
- **THEN** el proceso corre como usuario no root y el healthcheck reporta el
  servicio como sano cuando el backend responde en su endpoint de salud

### Requirement: Imagen del frontend servida por nginx same-origin

El repositorio SHALL proporcionar un Dockerfile del frontend que construya la
aplicación con el lockfile congelado y sirva el `dist/` estático con nginx,
proxyando las rutas de API y de autenticación a backend y Keycloak bajo el
mismo origen público.

#### Scenario: SPA y rutas proxyadas bajo el mismo origen

- **WHEN** un navegador accede al origen público y navega a una ruta de la
  SPA, a una ruta de la API o al flujo de autenticación
- **THEN** la SPA se sirve en las rutas de la aplicación, la API y el flujo de
  autenticación se proxyean a sus servicios sin exponerlos directamente y la
  sesión por cookie funciona sin CORS

#### Scenario: Stream SSE sin buffering intermedio

- **WHEN** un cliente abre el stream de eventos en tiempo real a través de
  nginx
- **THEN** los eventos llegan sin buffering intermedio y con un timeout de
  lectura suficiente para una conexión de larga duración

### Requirement: Origen público inyectado en el build del frontend

El build de producción del frontend SHALL recibir el origen público absoluto
del frontend como parámetro de build y usarlo como `frontendUrl`, manteniendo
`backendUrl` relativo (same-origin).

#### Scenario: Build con origen público configurado

- **WHEN** se construye la imagen del frontend indicando el origen público de
  despliegue
- **THEN** la aplicación construida usa ese origen como `frontendUrl` y rutas
  relativas para la API

### Requirement: Compose de producción como override de la base

El repositorio SHALL proporcionar un `docker-compose.prod.yml` que se use
junto a `docker-compose.yml`, añadiendo los servicios de aplicación y el job
de provisioning sin redefinir la infraestructura base, y que publique solo el
puerto de nginx.

#### Scenario: Arranque del stack de producción

- **WHEN** se ejecuta `docker compose -f docker-compose.yml
  -f docker-compose.prod.yml up -d` con las variables obligatorias definidas
- **THEN** backend, frontend, Keycloak y las bases de datos arrancan en orden
  de dependencia de salud y la aplicación es accesible solo por el puerto de
  nginx

#### Scenario: Variable obligatoria ausente

- **WHEN** falta una variable obligatoria de producción (credenciales, origen
  público o secreto del cliente)
- **THEN** Compose falla antes de arrancar en lugar de usar un valor por
  defecto silencioso

### Requirement: Provisioning idempotente de Keycloak en producción

El despliegue de producción SHALL incluir un job one-shot que, tras el import
del realm, fije el secreto del cliente y las redirect URIs y post-logout URIs
al origen público, sin crear usuarios de prueba y sin pasos manuales.

#### Scenario: Primer arranque de producción

- **WHEN** el stack de producción arranca sobre volúmenes nuevos
- **THEN** el cliente del backend queda con su secreto y sus URIs de
  producción y el flujo de login funciona sin configuración manual en consola

#### Scenario: Re-ejecución del provisioning

- **WHEN** el job de provisioning se ejecuta sobre un Keycloak ya
  configurado
- **THEN** la configuración queda igual (idempotente) y el job termina sin
  duplicar ni alterar datos

### Requirement: CI valida los Dockerfiles sin publicar imágenes

El repositorio SHALL incluir un workflow de CI que construya las imágenes del
backend y del frontend en cada push a `main` y en cada pull request, sin
publicarlas a ningún registro.

#### Scenario: Push o pull request con Dockerfiles válidos

- **WHEN** se hace push a `main` o se abre/actualiza un pull request
- **THEN** el workflow construye ambas imágenes y reporta éxito

#### Scenario: Dockerfile roto

- **WHEN** un cambio rompe la construcción de alguna imagen
- **THEN** el workflow reporta estado fallido en el push o PR correspondiente

### Requirement: Despliegue de producción documentado

El repositorio SHALL documentar la ejecución del stack de producción y las
variables de entorno nuevas, sin registrar valores reales ni secretos en la
documentación versionada.

#### Scenario: Despliegue desde la documentación

- **WHEN** un operador sigue la documentación de despliegue de producción
  partiendo del ejemplo de variables de entorno
- **THEN** puede arrancar el stack completo sin pasos no documentados

### Requirement: Headers de seguridad en las respuestas estáticas de la SPA
El sistema SHALL enviar en las respuestas servidas directamente por nginx (documentos de la SPA y assets estáticos) los headers de seguridad `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy` con cámara y micrófono deshabilitados y geolocalización permitida solo para el propio origen.

#### Scenario: Respuesta de la SPA con headers de seguridad
- **WHEN** un user-agent solicita una ruta de la SPA o un asset estático con hash a través de nginx
- **THEN** la respuesta SHALL incluir `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy` con `camera=()`, `microphone=()` y `geolocation=(self)`

#### Scenario: Rutas proxyeadas sin headers de nginx
- **WHEN** un user-agent solicita una ruta proxyeada (`/api/`, `/api/v1/raids/stream`, `/oauth2/`, `/logout` o `/realms/`)
- **THEN** la respuesta SHALL no duplicar ni sobrescribir los headers de seguridad que envían el backend o Keycloak

#### Scenario: Respuesta estática sin Content-Security-Policy ni HSTS
- **WHEN** un user-agent solicita una ruta de la SPA o un asset estático sobre HTTP
- **THEN** la respuesta SHALL no incluir `Content-Security-Policy` ni `Strict-Transport-Security`
