# Design

## Context

Ver `proposal.md` (motivo) y el hallazgo 3 de
`revisiones/2026-12-23-informe-revision-backend.md`. La búsqueda de texto de
gimnasios se implementa en dos rutas dentro del mismo adapter de salida
(`GymRepositoryAdapter`, capa `adapter/out/persistence`, único conocedor de
Spring Data/JPA según `AGENTS.md`):

1. Listado general: `Specification` con `CriteriaBuilder.like` sobre
   `lower(name)` / `lower(address)`.
2. Filtrado por cercanía: consulta JPQL `searchNearbyWithSearch` con
   `lower(...) like :searchPattern`.

Ambas construyen el patrón como `"%" + search.toLowerCase() + "%"` sin
escapar. No hay otro `LIKE` en el backend. Las consultas ya son
parametrizadas: el problema es semántico, no de inyección.

## Goals / Non-Goals

**Goals:**

- Tratar `%`, `_` y `\` como literales en ambas rutas, con una única
  construcción del patrón para no divergir en el futuro.
- Declarar el carácter de escape explícitamente en las dos rutas (Criteria
  y JPQL), no depender del escape por defecto del motor.
- Cubrir la semántica literal con tests unitarios (patrón generado) y de
  integración (comportamiento real contra PostgreSQL).

**Non-Goals:**

- Cambios de API, de paginación o de insensibilidad a mayúsculas.
- Búsqueda por prefijo/sufijo, tokenización o normalización de acentos.
- Auditoría de otros `LIKE` (no existen fuera de gym).

## Decisions

### 1. Un único helper de patrón en `GymRepositoryAdapter`

Un método `private static` que escapa `\` primero y después `%` y `_`
(orden obligatorio: escapar la barra antes que los comodines) y envuelve el
resultado en `%...%`. Lo usan `searchNearby` y el `Specification`. Se mantiene
en el adapter porque el escape es una preocupación de persistencia (qué
significa `LIKE` en JPA/SQL), no una regla de negocio del dominio.

Alternativa descartada: escapar en `GymReadService` o en el controller —
mezcla la semántica de `LIKE` en capas que no conocen JPA y obligaría a
duplicar el escape por ruta.

### 2. `CriteriaBuilder.like` con carácter de escape explícito

Usar el overload `like(Expression<String>, String pattern, char escapeChar)`
con `'\\'`, en vez del overload de dos argumentos (que delega en el escape
por defecto del proveedor). El compilador valida la firma.

### 3. Cláusula `ESCAPE` en la JPQL de `searchNearbyWithSearch`

Añadir `ESCAPE '\'` junto a cada `like :searchPattern` para declarar el
escape de forma explícita y portable. En PostgreSQL el escape por defecto
ya es `\`, así que lo crítico es el escape de los comodines; la cláusula
evita depender de ese default. La sintaxis exacta del literal en JPQL/Hibernate
se verifica con el test de integración contra PostgreSQL (ver Riesgos); si
Hibernate rechazara esa forma, la alternativa es confiar en el escape por
defecto de PostgreSQL y documentarlo, manteniendo el escape de comodines.

## Risks / Trade-offs

- [La sintaxis `ESCAPE '\'` en JPQL no se acepta tal cual por Hibernate] →
  Mitigación: el test de integración `GymControllerTest` (Testcontainers con
  PostgreSQL real) lo ejercita antes de dar la tarea por hecha; fallback
  documentado en la decisión 3.
- [Escapar en el orden incorrecto (`%` antes que `\`)] → Mitigación: tests
  unitarios con entrada `a\b`, `100%` y `a_b` verifican el patrón exacto
  esperado (`%a\\b%`, `%100\%%`, `%a\_b%`).
- [Regresión en búsquedas normales] → Mitigación: el escape no altera
  términos sin caracteres especiales; el test existente que espera
  `"%centro%"` debe seguir pasando sin cambios.

## Migration Plan

Sin migración de datos ni de configuración. El cambio es solo de código y
tests; rollback = revertir el commit. No hay ventana de despliegue especial.
