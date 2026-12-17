# Agents - Raids PKMN

## Descripción de la Aplicación

**Raids PKMN** es una aplicación web que permite a los jugadores de Pokémon GO crear textos formateados con la información de una raid que desean realizar, para copiarlos al portapapeles y compartirlos fácilmente en chats de WhatsApp, Discord, Telegram u otras redes sociales, con el fin de convocar a otras personas a participar en la raid.

## Stack Tecnológico

### Backend
- **Java 21**
- **Spring Boot 4**

### Frontend
- **Angular 22**

## Funcionalidad Principal

1. El usuario ingresa los datos de la raid de Pokémon GO que quiere realizar (ubicación, nivel de raid, horario, gym, etc.).
2. La aplicación genera un texto formateado y listo para compartir.
3. El usuario puede copiar el texto al portapapeles con un solo clic.
4. El texto copiado se pega directamente en cualquier chat o red social para convocar a otros jugadores.

## Reglas para Agentes

- **Skills de buenas prácticas**: Antes de implementar o revisar código, revisar los skills disponibles — `.agents/skills/` del repo y `~/.agents/skills/` del usuario — cuyos temas correspondan a la tarea (backend Spring Boot/Java, frontend Angular, testing, arquitectura, patrones de diseño, Docker, etc.), leer su `SKILL.md` y seguir las buenas prácticas que documentan.
- **Backend**: Seguir las convenciones de Spring Boot 4 y Java 21 (records, sealed classes, pattern matching, virtual threads cuando aplique), aplicar principios SOLID.
- **Frontend**: Seguir las convenciones de Angular 22 (signals, standalone components, control flow syntax `@if`/`@for`).
- **Frontend — lint y format**: Antes de commitear cambios del frontend, ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos queden en verde (Prettier con `printWidth: 100` y `singleQuote: true`; `pnpm format:check` verifica sin escribir).
- **API REST**: Comunicación entre frontend y backend mediante endpoints REST con JSON.
- **No guardar datos sensibles**: La aplicación no almacena información personal del usuario.
- **Priorizar usabilidad**: El flujo debe ser rápido y simple — ingresar datos, generar texto, copiar, listo.
