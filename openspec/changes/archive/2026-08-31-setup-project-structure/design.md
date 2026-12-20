## Context

El repositorio está vacío aparte del tooling de OpenSpec/OpenCode. Ver proposal.md - Why. Este change establece una estructura de monorepo y herramientas de despliegue; aún no existe código de funcionalidad, por lo que el diseño se centra en la estructura de directorios y en el contrato de un script de despliegue. La aplicación prevista: los usuarios generan un texto formateado sobre una raid de Pokémon GO, lo copian al portapapeles y lo comparten para convocar a otros jugadores. Backend = Java 21 + Spring Boot 4; frontend = Angular 22.

## Goals / Non-Goals

**Goals:**
- Separación clara de backend y frontend como unidades desplegables independientes en la raíz del repo.
- Scaffolding de build mínimo para que cada parte sea reconocible y construible por sí sola.
- Un único `deploy.sh` en la raíz del repo que pueda desplegar backend, frontend o ambos.

**Non-Goals:**
- Cualquier funcionalidad de la aplicación (generación de raids, portapapeles, compartido en chat).
- Cableado de la comunicación backend↔frontend o CI/CD.
- Contenedorización o configuración de hosting de producción.

## Decisions

- **Estructura de monorepo** (`backend/` + `frontend/` en la raíz) frente a repos separados o una estructura de módulo único.
  - *Racional*: Parte de un único producto; contexto y tooling compartidos; coincide con la petición de "diferenciar backend del frontend".
  - *Alternativas consideradas*: repos separados (más overhead, peor descubribilidad); una única app que mezcla ambos (contradice el objetivo).
- **deploy.sh en la raíz del repo** con un argumento posicional de target.
  - Contrato: `deploy.sh backend`, `deploy.sh frontend`, `deploy.sh all` (o una flag combinada equivalente); un argumento ausente/desconocido imprime el uso y sale con código distinto de cero.
  - *Racional*: CLI simple y descubrible; coincide con la petición de desplegar "una de la otra o ambas a la vez".
  - *Alternativas consideradas*: scripts separados por parte (más archivos, sin despliegue combinado); Makefile (tooling extra, poco obvio).
- **Scaffolding mínimo**: `backend` recibe un esqueleto de proyecto Spring Boot (p. ej. `pom.xml` apuntando a Java 21 / Spring Boot 4); `frontend` recibe un esqueleto de proyecto Angular (p. ej. `angular.json` / `package.json` apuntando a Angular 22).
  - *Racional*: establece la construibilidad sin especificar prematuramente dependencias cargadas de funcionalidad.
  - *Nota*: el método real de scaffolding (Spring Initializr vs manual) es un detalle de implementación para apply.

## Risks / Trade-offs

- [Los comandos exactos de scaffolding pueden no estar disponibles en la máquina] → Mitigación: apply verifica la disponibilidad de las herramientas (mvn/java, node/pnpm) y recurre a archivos de configuración manuales mínimos.
- [La semántica del target `all` puede ser ambigua] → Mitigación: tratar `all` como invocar backend y luego frontend secuencialmente; mantener el orden consistente y documentado en el texto de uso.
- [El scaffolding mínimo puede requerir reestructuración más adelante] → Mitigación: mantener los directorios independientes de modo que la reestructuración sea local por parte.