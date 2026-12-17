# Design

**Diseño deliberadamente omitido.** Las condiciones para incluir `design.md` (cambio
cross-cutting, nueva dependencia externa, cambio de modelo de datos, complejidad de
seguridad/rendimiento/migración, ambigüedad que requiera decisión técnica previa) no se
aplica a este change: la consolidación es un cambio de formato y ubicación de configuración
sin nueva dependencia ni cambio de datos.

La única decisión —consolidar todo en `application.yml` y eliminar `application.properties`—
está registrada en el proposal, junto con la alternativa (consolidar en `.properties`,
descartada por la verbosidad de aplanar el bloque OAuth2) y la verificación prevista.