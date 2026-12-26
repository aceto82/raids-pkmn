# pokemon-service Specification

## Purpose

Exponer una API REST para consultar el catálogo de Pokémon y el detalle de cada uno (incluyendo sus sprites), para que el frontend pueda seleccionar el jefe de la raid.

## Requirements

### Requirement: Listar Pokémon paginados y buscables
El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de Pokémon, con filtrado opcional por nombre. El tamaño de página SHALL tener un tope máximo de 100 elementos (un `size` mayor se recorta al tope y la respuesta refleja el tamaño efectivo). Los parámetros de paginación inválidos (`page` negativo o `size` menor que 1) SHALL rechazarse con HTTP 400 y un mensaje de error descriptivo.

#### Scenario: Listar todos los Pokémon
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?page=0&size=20`
- **THEN** la respuesta es HTTP 200 con una lista paginada de Pokémon y metadatos de paginación (totalElements, totalPages, pageNumber, pageSize)

#### Scenario: Buscar Pokémon por nombre
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=charizard&page=0&size=20`
- **THEN** la respuesta contiene únicamente Pokémon cuyo nombre contiene "charizard", sin distinguir mayúsculas de minúsculas

#### Scenario: Cada Pokémon de la lista incluye sprite
- **WHEN** un usuario autenticado consulta la lista de Pokémon
- **THEN** cada elemento incluye su id, su nombre, sus tipos y la URL del sprite normal (ilustración oficial)

#### Scenario: Resultado de búsqueda vacío
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=xxxxnoexiste`
- **THEN** la respuesta es HTTP 200 con una lista vacía y totalElements igual a 0

#### Scenario: Autenticación requerida
- **WHEN** un cliente sin sesión realiza GET `/api/v1/pokemons`
- **THEN** la respuesta es HTTP 401 Unauthorized

#### Scenario: Tamaño de página por encima del tope
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?size=1000000`
- **THEN** la respuesta es HTTP 200 con como máximo 100 elementos y los metadatos reflejan el tamaño de página efectivo (100)

#### Scenario: Parámetros de paginación inválidos
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?page=-1` o GET `/api/v1/pokemons?size=-5` o GET `/api/v1/pokemons?size=0`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición no se procesa

### Requirement: Obtener detalle de un Pokémon
El sistema SHALL exponer un endpoint GET que devuelva el detalle de un Pokémon por su ID, incluyendo sus tipos y sus sprites normal y shiny derivados de las ilustraciones oficiales.

#### Scenario: Obtener Pokémon existente
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons/1`
- **THEN** la respuesta es HTTP 200 con el detalle del Pokémon: id, nombre, tipos y sprites `front_default` y `front_shiny` apuntando a las ilustraciones oficiales (`other/official-artwork/` y `other/official-artwork/shiny/`)

#### Scenario: Pokémon no encontrado
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons/999999` y no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

### Requirement: Catálogo de Pokémon desde PokeAPI
El sistema SHALL cargar el catálogo de Pokémon al arrancar la aplicación desde el snapshot empaquetado, sin depender de la red en el camino crítico del arranque, y SHALL refrescarlo de forma asíncrona desde la PokeAPI (`/api/v2/pokemon`) después del arranque, incluyendo el Pokédex completo que la API devuelve (identificador numérico y nombre). El sistema SHALL derivar las URLs de los sprites (normal y shiny) determinísticamente a partir del identificador.

#### Scenario: Catálogo completo al arrancar
- **WHEN** la aplicación arranca
- **THEN** el endpoint `/api/v1/pokemons` devuelve un catálogo no vacío obtenido del snapshot empaquetado, sin esperar a la PokeAPI

#### Scenario: Sprites válidos derivados del id
- **WHEN** un usuario autenticado consulta la lista o el detalle de un Pokémon del catálogo
- **THEN** las URLs `front_default` y `front_shiny` apuntan a rutas existentes del repositorio de sprites de PokeAPI y corresponden al identificador del Pokémon

#### Scenario: Fallback cuando PokeAPI no está disponible
- **WHEN** la aplicación arranca y el refresco asíncrono desde la PokeAPI falla (API no disponible, lentitud o catálogo vacío)
- **THEN** el sistema conserva el catálogo del snapshot empaquetado y el endpoint `/api/v1/pokemons` sigue devolviendo una lista no vacía sin fallar

#### Scenario: Refresco asíncrono desde la PokeAPI
- **WHEN** la aplicación ha arrancado y la PokeAPI está disponible
- **THEN** el catálogo en memoria se actualiza de forma atómica con el Pokédex completo obtenido de la PokeAPI y el endpoint devuelve ese catálogo

#### Scenario: Búsqueda y detalle sin cambios
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=<texto>` o GET `/api/v1/pokemons/{id}`
- **THEN** la respuesta mantiene el comportamiento actual: filtrado por nombre sin distinguir mayúsculas y detalle con sprites, con 404 para identificadores inexistentes

### Requirement: Propagación del catálogo refrescado
El sistema SHALL servir el catálogo de Pokémon refrescado desde la PokeAPI a todos sus consumidores (búsqueda y detalle de Pokémon, y resolución de los sprites de los jefes de las raids) sin requerir el reinicio de la aplicación.

#### Scenario: Consumidores sirven el catálogo refrescado
- **WHEN** el refresco asíncrono reemplaza de forma atómica el catálogo en memoria tras el arranque
- **THEN** la búsqueda, el detalle de Pokémon y la resolución de sprites de raids sirven el catálogo refrescado sin que sea necesario reiniciar la aplicación

### Requirement: Tipos de Pokémon desde la PokeAPI y snapshot empaquetado
El sistema SHALL reconstruir el mapa `id→tipos` en cada refresco desde la PokeAPI invirtiendo los endpoints de tipos (`/type`), ordenando los tipos de cada Pokémon por su `slot`, y SHALL reemplazar el catálogo y el mapa de tipos como una sola unidad solo cuando el refresco completo (listado de Pokémon y tipos) tenga éxito. Los tipos del arranque sin red SHALL salir del snapshot empaquetado de Pokémon, y SHALL incluirse en las respuestas de lista y detalle.

#### Scenario: Tipos de un Pokémon nuevo tras el refresco
- **WHEN** la PokeAPI incorpora un Pokémon cuyo id no estaba en el snapshot empaquetado y el refresco tiene éxito
- **THEN** la lista y el detalle de ese Pokémon incluyen sus tipos obtenidos de la PokeAPI, sin requerir reinicio ni regenerar el recurso empaquetado

#### Scenario: Tipos ordenados por slot
- **WHEN** un Pokémon tiene dos tipos y el refresco tiene éxito
- **THEN** sus tipos se devuelven con el tipo primario (slot 1) primero y el secundario (slot 2) después

#### Scenario: Fallo en los tipos conserva catálogo y tipos anteriores
- **WHEN** el listado de Pokémon responde pero la obtención de tipos falla, o viceversa, y se agotan los reintentos
- **THEN** el sistema conserva tanto el catálogo como el mapa de tipos anteriores y los endpoints siguen sirviendo ese estado sin fallar

#### Scenario: Fallback de arranque sin PokeAPI incluye tipos
- **WHEN** la aplicación arranca sin PokeAPI disponible y se consulta la lista o el detalle de un Pokémon
- **THEN** las respuestas incluyen los tipos del snapshot empaquetado de Pokémon, sin fallar el arranque

#### Scenario: Id ausente del union de tipos
- **WHEN** un Pokémon del listado no aparece en ningún endpoint de tipos durante el refresco
- **THEN** el refresco tiene éxito y ese Pokémon se sirve con lista de tipos vacía

### Requirement: Refresco periódico del catálogo
El sistema SHALL refrescar el catálogo de Pokémon periódicamente desde la PokeAPI mientras la aplicación está en ejecución, sin requerir reinicio, y SHALL no ejecutar dos refrescos en paralelo.

#### Scenario: Refresco periódico sin reinicio
- **WHEN** transcurre el intervalo de refresco periódico con la aplicación en ejecución y la PokeAPI está disponible
- **THEN** el catálogo en memoria se actualiza de forma atómica con el Pokédex completo obtenido de la PokeAPI, sin que sea necesario reiniciar la aplicación

#### Scenario: Refresco periódico no solapa ejecuciones
- **WHEN** un refresco periódico se dispara mientras otro refresco ya está en curso
- **THEN** el refresco solapado no inicia una segunda obtención concurrente y el catálogo se reemplaza como máximo una vez por ciclo completado

### Requirement: Reintentos con backoff en el refresco del catálogo
El sistema SHALL reintentar el refresco del catálogo ante fallos transitorios de la PokeAPI, esperando un intervalo creciente entre intentos, y SHALL conservar el último catálogo válido cuando se agotan los intentos.

#### Scenario: Fallo transitorio recuperado por reintento
- **WHEN** un refresco falla transitoriamente y un intento posterior obtiene el Pokédex completo
- **THEN** el catálogo en memoria se actualiza con los datos obtenidos y no se registra el fallo como definitivo

#### Scenario: Reintentos agotados conservan el último catálogo
- **WHEN** todos los intentos de un ciclo de refresco fallan
- **THEN** el sistema conserva el catálogo anterior (snapshot o último refresco exitoso) y el endpoint `/api/v1/pokemons` sigue sirviendo ese catálogo sin fallar

### Requirement: Configuración del catálogo validada al arrancar
El sistema SHALL validar la configuración del catálogo de Pokémon al arrancar y SHALL fallar el arranque si falta o es inválida alguna clave obligatoria (endpoint de la PokeAPI, tamaño de página, timeouts, intervalo y backoff de refresco, número de intentos o recurso del snapshot).

#### Scenario: Arranque con configuración del catálogo ausente o incompleta
- **WHEN** la aplicación arranca sin el endpoint de la PokeAPI, sin el recurso del snapshot o sin alguno de los timeouts de refresco
- **THEN** el arranque falla con un error de configuración visible, en vez de degradar en silencio o fallar aguas abajo

#### Scenario: Arranque con valores numéricos inválidos
- **WHEN** la aplicación arranca con tamaño de página, número de intentos o timeouts no positivos
- **THEN** el arranque falla con un error de configuración visible

#### Scenario: Arranque con configuración del catálogo válida
- **WHEN** la aplicación arranca con toda la configuración del catálogo presente y válida
- **THEN** el arranque tiene éxito y el catálogo se carga desde el snapshot empaquetado como hasta ahora
