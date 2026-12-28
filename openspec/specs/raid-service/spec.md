# raid-service Specification

## Purpose

Define el servicio de backend que persiste las raids convocadas, gobierna su ciclo de vida (activa, inactiva, eliminada), gestiona la confirmación de asistencia por usuario y notifica en tiempo real los cambios a todos los usuarios conectados.

## Requirements

### Requirement: Crear raid con validación de horario
El sistema SHALL exponer un endpoint autenticado para crear una raid con los datos del formulario (gimnasio, jefe, nivel, tipo, color del gimnasio, clima, ronda, hora, confirmados iniciales). La hora establecida SHALL validarse contra el reloj del servidor: SHALL rechazarse si es anterior a la hora actual del servidor o si supera las 3 horas respecto a ella. El frontend SHALL enviar la hora en formato ISO-8601 con el offset de la zona horaria del cliente.

#### Scenario: Crear raid con horario válido
- **WHEN** un usuario autenticado crea una raid con una hora dentro de las próximas 3 horas
- **THEN** la raid se persiste y la respuesta es HTTP 201 con la raid creada

#### Scenario: Hora anterior a la del servidor
- **WHEN** un usuario autenticado intenta crear una raid con una hora anterior a la hora actual del servidor
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Hora más de 3 horas en el futuro
- **WHEN** un usuario autenticado intenta crear una raid con una hora más de 3 horas respecto a la hora actual del servidor
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Crear raid sin autenticación
- **WHEN** un cliente no autenticado intenta crear una raid
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Rechazar cuerpos de creación de raid inválidos con 400
El sistema SHALL rechazar con HTTP 400 y un mensaje de error descriptivo toda petición de creación de raid cuyo cuerpo incumpla las restricciones de sus campos: campos obligatorios ausentes (`gymId`, `levelId`, `raidTime`, `bossName` no vacío, `gymColor`), longitudes máximas (`bossName` 255 caracteres, `gymColor` 10 caracteres), valores no permitidos (`gymColor` distinto de `blue`, `red`, `yellow` o `white`), rangos (`bossId` positivo, `round` entre 1 y 6, `initialConfirmed` entre 1 y 20) y como máximo 2 tipos de jefe. En todos los casos la raid no se persiste.

#### Scenario: Crear raid sin un campo obligatorio
- **WHEN** un usuario autenticado intenta crear una raid con un cuerpo que omite un campo obligatorio (p. ej. `bossName` o `gymColor` nulos)
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Ronda fuera de rango
- **WHEN** un usuario autenticado intenta crear una raid con `round` menor que 1 o mayor que 6
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Confirmados iniciales fuera de rango
- **WHEN** un usuario autenticado intenta crear una raid con `initialConfirmed` menor que 1 o mayor que 20
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Identificador de jefe no positivo
- **WHEN** un usuario autenticado intenta crear una raid con `bossId` no positivo
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Nombre del jefe demasiado largo
- **WHEN** un usuario autenticado intenta crear una raid con `bossName` de más de 255 caracteres
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Color del gimnasio ausente o demasiado largo
- **WHEN** un usuario autenticado intenta crear una raid con `gymColor` nulo o de más de 10 caracteres
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Color del gimnasio no permitido
- **WHEN** un usuario autenticado intenta crear una raid con un `gymColor` que no es `blue`, `red`, `yellow` ni `white` (p. ej. `"morado"`)
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Demasiados tipos de jefe
- **WHEN** un usuario autenticado intenta crear una raid con más de 2 tipos de jefe
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

### Requirement: Listar raids activas
El sistema SHALL exponer un endpoint autenticado que devuelva las raids activas paginadas en servidor mediante `page` y `size`, con el tope máximo de elementos por página compartido con el resto de la API. La respuesta SHALL incluir metadatos de paginación planos. Cada raid SHALL incluir los datos del gimnasio, del jefe (nombre, tipos, shiny, oscuro), del nivel, la hora establecida, la cantidad de confirmados y si el usuario actual ha confirmado asistencia.

#### Scenario: Listar raids activas
- **WHEN** un usuario autenticado consulta las raids activas (hora establecida + 20 minutos posterior a la hora del servidor)
- **THEN** la respuesta es HTTP 200 con la primera página de raids activas, cada una con sus datos de gimnasio, jefe, nivel, hora y cantidad de confirmados, junto con los metadatos de paginación

#### Scenario: Raid inactiva excluida de la lista
- **WHEN** una raid cuya hora establecida hace más de 20 minutos sigue en la base de datos
- **THEN** esa raid no aparece en la lista de raids activas

#### Scenario: Indicar confirmación del usuario actual
- **WHEN** un usuario autenticado que ya confirmó asistencia consulta las raids
- **THEN** esa raid aparece en la lista con el indicador de que el usuario actual confirmó

#### Scenario: Listar raids activas paginadas
- **WHEN** un usuario autenticado consulta el listado de raids activas con `page=0` y `size=8`
- **THEN** la respuesta contiene hasta 8 raids activas ordenadas por hora establecida y los metadatos de paginación (página actual, tamaño, total de elementos y total de páginas)

#### Scenario: Tamaño de página por encima del tope
- **WHEN** un usuario autenticado consulta el listado de raids activas con un `size` mayor que el tope máximo compartido de la API
- **THEN** la respuesta devuelve como máximo el tope de elementos por página

### Requirement: Rechazar size cero en el listado de raids activas
El sistema SHALL rechazar con HTTP 400 y un mensaje de error descriptivo toda consulta al listado de raids activas con `size=0`, sin procesar la petición ni devolver metadatos de paginación inconsistentes.

#### Scenario: size cero rechazado
- **WHEN** un usuario autenticado consulta el listado de raids activas con `size=0`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición no se procesa

### Requirement: Ciclo de vida de la raid
El sistema SHALL considerar activa una raid hasta 20 minutos después de su hora establecida y SHALL eliminar de la base de datos, junto con sus confirmaciones, toda raid cuya hora establecida haya ocurrido hace más de 24 horas.

#### Scenario: Inactivación a los 20 minutos
- **WHEN** una raid alcanza 20 minutos después de su hora establecida
- **THEN** deja de considerarse activa y desaparece de la lista de raids activas

#### Scenario: Borrado pasado el día
- **WHEN** una raid cuya hora establecida ocurrió hace más de 24 horas
- **THEN** la raid y sus confirmaciones se eliminan de la base de datos

### Requirement: Confirmación de asistencia por usuario
El sistema SHALL permitir que todo usuario autenticado confirme su asistencia a una raid activa y SHALL permitir quitar esa confirmación. La confirmación SHALL ser única por usuario y raid; la cantidad de confirmados de una raid SHALL ser el valor inicial registrado al crearse más el número de confirmaciones activas. No SHALL permitirse confirmar una raid inactiva o inexistente.

#### Scenario: Confirmar asistencia
- **WHEN** un usuario autenticado confirma su asistencia a una raid activa
- **THEN** la cantidad de confirmados de la raid incrementa en 1 y la respuesta es HTTP 200

#### Scenario: Quitar confirmación
- **WHEN** un usuario autenticado que confirmó asistencia quita su confirmación de una raid activa
- **THEN** la cantidad de confirmados de la raid decrementa en 1 y la respuesta es HTTP 200

#### Scenario: Sin doble conteo por usuario
- **WHEN** un usuario autenticado intenta confirmar dos veces su asistencia a la misma raid
- **THEN** la cantidad de confirmados incrementa una sola vez

#### Scenario: Confirmaciones concurrentes del mismo usuario
- **WHEN** el mismo usuario autenticado confirma su asistencia a la misma raid activa desde dos dispositivos a la vez (dos peticiones concurrentes)
- **THEN** ambas peticiones responden HTTP 200, la cantidad de confirmados incrementa una sola vez y queda una única confirmación para ese usuario y raid

#### Scenario: Confirmar raid inactiva o inexistente
- **WHEN** un usuario autenticado intenta confirmar asistencia a una raid inactiva o que no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

### Requirement: Eliminar raid por su creador
El sistema SHALL permitir que el creador de una raid la elimine, junto con sus confirmaciones. Los demás usuarios autenticados SHALL recibir un error de acceso denegado al intentar eliminarla.

#### Scenario: Creador elimina su raid
- **WHEN** el creador de una raid solicita su eliminación
- **THEN** la raid y sus confirmaciones se eliminan y la respuesta es HTTP 204

#### Scenario: Usuario distinto intenta eliminar
- **WHEN** un usuario autenticado que no es el creador solicita eliminar una raid
- **THEN** la respuesta es HTTP 403 Forbidden y la raid se conserva

### Requirement: Notificación en tiempo real mediante SSE
El sistema SHALL exponer un stream de eventos Server-Sent Events autenticado que notifique a todos los clientes conectados: la creación de una raid, los cambios en la cantidad de confirmados (confirmar o quitar) y la eliminación de una raid. El stream SHALL incluir los datos necesarios para que cada cliente actualice su lista sin volver a consultarla por completo cuando sea posible.

#### Scenario: Raid nueva notificada a los conectados
- **WHEN** un usuario crea una raid y hay otros clientes con el stream abierto
- **THEN** todos los clientes conectados reciben el evento de raid creada

#### Scenario: Cambio de confirmados propagado
- **WHEN** un usuario confirma o quita su asistencia a una raid
- **THEN** todos los clientes conectados reciben el evento de cambio de confirmados con la nueva cantidad

#### Scenario: Raid eliminada propagada
- **WHEN** el creador elimina una raid
- **THEN** todos los clientes conectados reciben el evento de raid eliminada

#### Scenario: Stream requiere autenticación
- **WHEN** un cliente no autenticado intenta abrir el stream de eventos
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Los eventos SSE se difunden únicamente tras el commit exitoso
El sistema SHALL difundir cada evento del stream SSE únicamente después del commit
exitoso de la transacción que originó el cambio (creación de una raid, confirmar o
quitar la confirmación de asistencia, y eliminación de una raid). Si la operación
termina en rollback, ningún cliente conectado recibe su evento.

#### Scenario: Operación revertida no notifica
- **WHEN** una operación que crearía, modificaría o eliminaría una raid termina en
  rollback (su transacción no llega a commit)
- **THEN** ningún cliente conectado recibe el evento de esa operación

### Requirement: Heartbeat periódico en el stream SSE
El sistema SHALL enviar un comentario heartbeat a todos los clientes conectados al stream SSE aproximadamente cada 30 segundos. El heartbeat SHALL ser un comentario SSE —ignorado por los clientes `EventSource`— y NO un evento de dominio: los clientes conectados SHALL seguir recibiendo únicamente los eventos de dominio del stream.

#### Scenario: Heartbeat enviado a los clientes conectados
- **WHEN** transcurre el intervalo de heartbeat y hay clientes con el stream abierto
- **THEN** todos los clientes conectados reciben un comentario heartbeat que su cliente `EventSource` ignora, sin que se genere ningún evento de dominio

#### Scenario: Heartbeat sin suscriptores
- **WHEN** transcurre el intervalo de heartbeat y no hay clientes conectados al stream
- **THEN** el heartbeat no tiene efecto y no se produce ningún error

### Requirement: Retiro de clientes con conexión muerta del stream SSE
Cuando el envío del heartbeat a un cliente falle porque su conexión está muerta, el sistema SHALL retirar ese cliente del registro de suscritos para que no acumule recursos del servidor. Los demás clientes conectados SHALL seguir recibiendo eventos de dominio con normalidad.

#### Scenario: Cliente con conexión muerta retirado del registro
- **WHEN** el heartbeat intenta enviar datos a un cliente cuya conexión TCP está muerta y el envío falla
- **THEN** ese cliente se retira del registro de suscritos y deja de consumir recursos del servidor

#### Scenario: Clientes sanos afectados por la limpieza
- **WHEN** un cliente con conexión muerta es retirado del registro durante un heartbeat
- **THEN** los clientes restantes siguen recibiendo eventos de dominio con normalidad

### Requirement: Difusión SSE no bloqueada por clientes lentos
La difusión de eventos y el heartbeat SHALL entregarse de forma que un suscriptor que no consume no retrase la entrega a los demás suscriptores ni bloquee la operación que originó el evento.

#### Scenario: Cliente lento no retrasa a los demás
- **WHEN** un suscriptor no consume los mensajes que le llegan y otro suscriptor está conectado y consumiendo
- **THEN** el suscriptor que consume recibe los eventos de dominio con normalidad sin esperar al cliente lento

#### Scenario: La operación que origina el evento no espera a los clientes
- **WHEN** una operación de raid llega a commit mientras algún suscriptor no consume
- **THEN** la operación se completa y responde sin esperar a que ese suscriptor reciba el evento

### Requirement: Cola acotada por suscriptor
Cada suscriptor SHALL tener una cola de entrega de capacidad configurada (default 32 mensajes) por la que se le entregan los eventos de dominio y los heartbeats, en el orden en que fueron encolados.

#### Scenario: Entrega en orden por suscriptor
- **WHEN** varios eventos de dominio y heartbeats se encolan para un mismo suscriptor
- **THEN** el suscriptor los recibe en el mismo orden en que fueron encolados

#### Scenario: Cola sin suscriptores
- **WHEN** se difunde un evento y no hay suscriptores conectados
- **THEN** la difusión no tiene efecto y no se produce ningún error

### Requirement: Desconexión de suscriptores que no consumen
Cuando la cola de un suscriptor esté llena porque no consume, el sistema SHALL desconectarlo del registro y cerrar su conexión para que no acumule recursos ni bloquee a los demás. Los demás suscriptores SHALL seguir recibiendo eventos con normalidad.

#### Scenario: Suscriptor con cola llena es desconectado
- **WHEN** se intenta entregar un mensaje a un suscriptor cuya cola está llena por no consumir
- **THEN** ese suscriptor se retira del registro y su conexión se cierra

#### Scenario: Desconexión por cola llena no afecta a los demás
- **WHEN** un suscriptor es desconectado por tener la cola llena
- **THEN** los suscriptores restantes siguen recibiendo eventos de dominio con normalidad

#### Scenario: Suscriptor desconectado por cola llena deja de recibir
- **WHEN** un suscriptor fue desconectado por tener la cola llena y se difunde un evento posterior
- **THEN** el suscriptor desconectado no recibe el evento y no se produce ningún error

### Requirement: Límite global de suscriptores del stream SSE
El sistema SHALL admitir como máximo un número configurable de suscriptores simultáneos al stream (default 500). Al alcanzarse el límite, abrir el stream SHALL rechazarse con HTTP 503 sin crear una conexión nueva.

#### Scenario: Suscripción dentro del límite
- **WHEN** un cliente autenticado abre el stream y el número de suscriptores es inferior al límite
- **THEN** el sistema acepta la suscripción y el cliente recibe el stream de eventos

#### Scenario: Suscripción al alcanzar el límite
- **WHEN** un cliente autenticado abre el stream y ya hay suscriptores hasta el límite
- **THEN** la respuesta es HTTP 503 y no se crea ninguna conexión adicional

#### Scenario: Hueco liberado por una desconexión
- **WHEN** un suscriptor se desconecta y otro cliente abre el stream
- **THEN** el sistema acepta la nueva suscripción dentro del límite

### Requirement: Límite de raids activas por usuario
El sistema SHALL limitar cada usuario autenticado a un máximo de 20 raids activas (raids cuya hora establecida más 20 minutos sea posterior a la hora actual del servidor). Cuando el usuario ya tenga 20 raids activas, toda nueva petición de creación SHALL rechazarse con HTTP 409 y un mensaje de error descriptivo, sin persistir la raid. Las eliminaciones y la expiración por limpieza de retención SHALL liberar plaza para nuevas creaciones.

#### Scenario: Crear la vigésima primera raid activa
- **WHEN** un usuario autenticado con 19 raids activas publica una nueva raid válida
- **THEN** la raid se crea con éxito y queda como su vigésima raid activa

#### Scenario: Superar el límite de raids activas
- **WHEN** un usuario autenticado con 20 raids activas intenta publicar otra raid
- **THEN** la petición se rechaza con HTTP 409 y un mensaje indicando que alcanzó el máximo de raids activas, y la raid no se persiste

#### Scenario: Liberar plaza tras eliminar una raid
- **WHEN** un usuario con 20 raids activas elimina una de sus raids y a continuación publica otra
- **THEN** la nueva raid se crea con éxito

### Requirement: Filtrar raids activas por ciudad
El sistema SHALL aceptar un parámetro opcional `city` en el listado de raids activas
que restringe la respuesta a las raids cuyo gimnasio pertenece a esa ciudad. El filtrado
SHALL aplicarse antes de paginar, de modo que los metadatos de paginación reflejen
únicamente las raids de la ciudad pedida.

#### Scenario: Filtrar raids por ciudad
- **WHEN** un usuario autenticado consulta las raids activas con `city=Barrancabermeja`
- **THEN** la respuesta contiene únicamente raids activas cuyos gimnasios pertenecen a
  "Barrancabermeja", junto con los metadatos de paginación de ese subconjunto

#### Scenario: Filtrar por ciudad combinando paginación
- **WHEN** un usuario autenticado consulta las raids activas con `city=Barrancabermeja`,
  `page=0` y `size=8`
- **THEN** la respuesta contiene como máximo 8 raids activas de esa ciudad ordenadas por
  hora establecida y los metadatos reflejan el total de raids activas de esa ciudad

#### Scenario: Ciudad sin raids activas
- **WHEN** un usuario autenticado consulta las raids activas con una ciudad que no tiene
  gimnasios o que no tiene raids activas
- **THEN** la respuesta es HTTP 200 con una lista vacía y metadatos de paginación con
  cero elementos

#### Scenario: Sin parámetro de ciudad
- **WHEN** un usuario autenticado consulta las raids activas sin `city`
- **THEN** el comportamiento es el mismo que antes del cambio: todas las raids activas,
  paginadas

#### Scenario: Filtrar por ciudad requiere autenticación
- **WHEN** un cliente no autenticado consulta las raids activas con `city`
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Filtrar raids activas por cercanía
El listado de raids activas SHALL aceptar `lat`, `lng` y `radiusKm` como parámetros
opcionales all-or-nothing. Con los tres presentes, SHALL limitar la respuesta a las
raids activas cuyo gimnasio esté a distancia Haversine <= `radiusKm` km del punto,
ordenadas por cercanía y paginadas sobre ese subconjunto, con `distanceKm` (1 decimal)
en cada raid. `radiusKm` SHALL aceptar solo 10, 25, 40 y 55. Con filtro activo, `city`
SHALL ignorarse. Sin ellos, el listado SHALL comportarse como antes. Las raids cuyo
gimnasio ya no se resuelve como activo durante la consulta SHALL excluirse del
resultado en lugar de provocar un error, y los metadatos de paginación SHALL
reflejar solo el subconjunto restante.

#### Scenario: Filtrar raids por radio
- **WHEN** un usuario autenticado consulta las raids activas con
  `lat=7.0676&lng=-73.8534&radiusKm=40`
- **THEN** la respuesta contiene únicamente raids activas cuyos gimnasios están a menos
  de 40 km de ese punto, ordenadas de menor a mayor distancia, cada una con su campo
  `distanceKm`, y los metadatos de paginación reflejan solo ese subconjunto

#### Scenario: Radio inválido rechazado
- **WHEN** un usuario autenticado consulta las raids activas con `radiusKm=30`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición
  no se procesa

#### Scenario: Coordenadas fuera de rango rechazadas
- **WHEN** un usuario autenticado consulta las raids activas con `lat=95`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición
  no se procesa

#### Scenario: Parámetros de distancia incompletos
- **WHEN** un usuario autenticado consulta las raids activas con `lat` pero sin `lng` ni
  `radiusKm`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo

#### Scenario: Sin raids dentro del radio
- **WHEN** un usuario autenticado consulta con un punto y radio que no contiene raids
  activas
- **THEN** la respuesta es HTTP 200 con una lista vacía y metadatos de paginación con
  cero elementos

#### Scenario: Sin parámetros de distancia
- **WHEN** un usuario autenticado consulta las raids activas sin `lat`, `lng` ni
  `radiusKm`
- **THEN** el comportamiento es el mismo que antes del cambio: raids activas paginadas
  por hora establecida, sin campo `distanceKm`

#### Scenario: Filtrar por cercanía requiere autenticación
- **WHEN** un cliente no autenticado consulta las raids activas con parámetros de
  distancia
- **THEN** la respuesta es HTTP 401 Unauthorized

#### Scenario: Gimnasio desactivado durante la consulta
- **WHEN** un usuario autenticado consulta las raids activas por cercanía y un
  gimnasio deja de resolverse como activo entre la resolución de gimnasios del
  radio y la resolución de sus datos
- **THEN** la respuesta es HTTP 200, excluye las raids de ese gimnasio, incluye el
  resto ordenadas por cercanía y los metadatos de paginación reflejan solo el
  subconjunto restante

### Requirement: Crear raid solo en gimnasios ACTIVO
El sistema SHALL crear una raid únicamente sobre un gimnasio con estado `ACTIVO`. Un gimnasio `PENDIENTE` o `INACTIVO` SHALL rechazarse de la misma forma que un gimnasio inexistente.

#### Scenario: Crear raid en un gimnasio activo
- **WHEN** un usuario autenticado crea una raid con horario válido sobre un gimnasio `ACTIVO`
- **THEN** la raid se persiste y la respuesta es HTTP 201 con la raid creada

#### Scenario: Crear raid en un gimnasio pendiente
- **WHEN** un usuario autenticado intenta crear una raid sobre un gimnasio `PENDIENTE`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Crear raid en un gimnasio inactivo
- **WHEN** un usuario autenticado intenta crear una raid sobre un gimnasio `INACTIVO`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

### Requirement: Crear raid solo con nivel activo
El sistema SHALL rechazar la creación de una raid cuyo nivel exista pero no tenga estado activo, de la misma forma que rechaza un nivel inexistente: HTTP 400 con un mensaje de error descriptivo y sin persistir la raid.

#### Scenario: Crear raid con nivel inactivo
- **WHEN** un usuario autenticado crea una raid indicando un nivel con estado inactivo (por ejemplo "Nivel 2" con estado "I")
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Crear raid con nivel activo
- **WHEN** un usuario autenticado crea una raid indicando un nivel con estado activo
- **THEN** la raid se persiste y la respuesta es HTTP 201 con la raid creada

### Requirement: Lecturas de raid solo resuelven niveles activos
El sistema SHALL resolver el nivel de una raid en las respuestas de detalle y listado únicamente cuando el nivel tenga estado activo; un nivel inactivo se trata como ausente en la respuesta, sin impedir la lectura de la raid.

#### Scenario: Raid histórica con nivel desactivado
- **WHEN** una raid ya persistida referencia un nivel que posteriormente quedó inactivo y un usuario autenticado consulta su detalle o el listado
- **THEN** la respuesta es HTTP 200 con la raid, sin incluir los datos del nivel

#### Scenario: Raid con nivel activo en el listado
- **WHEN** un usuario autenticado consulta el listado de raids activas y una raid referencia un nivel activo
- **THEN** la respuesta incluye los datos del nivel de esa raid

### Requirement: Límite de raids activas no superable bajo concurrencia
El sistema SHALL garantizar que creaciones concurrentes de raids por el
mismo usuario no superen el máximo de 20 raids activas: cuando el conteo
de raids activas ya es 20, toda creación adicional concurrente SHALL
rechazarse con HTTP 409, sin importar la simultaneidad de las peticiones.

#### Scenario: Creaciones concurrentes no superan el límite de raids activas
- **WHEN** un usuario autenticado con 19 raids activas envía dos peticiones
  de creación de raid válidas de forma concurrente
- **THEN** exactamente una de las dos peticiones crea la raid (quedando el
  usuario con 20 raids activas) y la otra se rechaza con HTTP 409, sin
  persistirse

#### Scenario: Creaciones concurrentes de distintos usuarios no se bloquean entre sí
- **WHEN** dos usuarios distintos envían peticiones de creación de raid
  válidas de forma concurrente, cada uno por debajo de su límite
- **THEN** ambas peticiones se aceptan con HTTP 201

### Requirement: Invariantes de la raid garantizados en el dominio
El sistema SHALL rechazar la creación de una raid cuyos campos incumplen los
invariantes del dominio, independientemente de la capa por la que entre la
petición.

#### Scenario: Identificador de jefe no positivo
- **WHEN** se intenta crear una raid con `bossId` menor o igual que cero
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Ronda o confirmados iniciales fuera de rango
- **WHEN** se intenta crear una raid con `round` fuera de 1–6 o
  `initialConfirmed` fuera de 1–20
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Color de gimnasio no permitido
- **WHEN** se intenta crear una raid con un `gymColor` distinto de `blue`,
  `red`, `yellow` o `white`
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Nombre del jefe ausente o demasiado largo
- **WHEN** se intenta crear una raid con `bossName` en blanco o de más de
  255 caracteres
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Referencias o instantes ausentes
- **WHEN** se intenta crear una raid sin `gymId`, sin `levelId`, sin
  `createdBy`, sin `raidTime` o sin `createdAt`
- **THEN** la respuesta es HTTP 400 y la raid no se crea

### Requirement: Normalización y validación de los tipos de jefe
El sistema SHALL normalizar `bossTypes` al crear una raid y rechazar los
valores malformados en vez de persistirlos.

#### Scenario: Tipos con espacios y duplicados
- **WHEN** se crea una raid con tipos como `[" fire ", "fire", "flying"]`
- **THEN** la respuesta es HTTP 201 y los tipos persistidos son `fire` y
  `flying`, sin espacios ni duplicados

#### Scenario: Tipo en blanco o nulo
- **WHEN** se crea una raid con un elemento de `bossTypes` en blanco o nulo
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Tipo con coma
- **WHEN** se crea una raid con un elemento de `bossTypes` que contiene una
  coma
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Demasiados tipos o CSV demasiado largo
- **WHEN** se crea una raid con más de 2 tipos o cuyo CSV de tipos supera
  los 100 caracteres
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Tipos ausentes
- **WHEN** se crea una raid sin `bossTypes`
- **THEN** la respuesta es HTTP 201 y la raid se crea sin tipos

### Requirement: Limpieza de retención acotada en memoria
La limpieza de retención SHALL eliminar las raids expiradas y sus confirmaciones mediante borrado por conjunto en la base de datos, filtrado por `raid_time`, sin cargar en memoria las entidades expiradas ni materializar la lista de sus identificadores. La cantidad de raids eliminadas SHALL reflejar únicamente el número de raids borradas, independientemente del volumen de raids expiradas acumuladas.

#### Scenario: Limpieza con muchas raids expiradas
- **WHEN** el job de limpieza se ejecuta y existen miles de raids cuya hora establecida ocurrió hace más de 24 horas
- **THEN** todas esas raids y sus confirmaciones se eliminan de la base de datos sin que la aplicación cargue las entidades expiradas ni construya una lista de identificadores en memoria

#### Scenario: Limpieza sin raids expiradas
- **WHEN** el job de limpieza se ejecuta y ninguna raid supera la retención de 24 horas
- **THEN** no se elimina ninguna raid ni confirmación y el conteo de eliminadas es cero

#### Scenario: Limpieza preserva raids dentro de la retención
- **WHEN** el job de limpieza se ejecuta y algunas raids tienen una hora establecida hace más de 24 horas y otras dentro de ese plazo
- **THEN** solo se eliminan las raids expiradas y sus confirmaciones, y las raids dentro de la retención quedan intactas

### Requirement: Detalle público de raid por id
El sistema SHALL exponer el detalle de una raid por su id sin exigir sesión, con los indicadores de usuario actual en falso: `confirmedByMe=false` y `canDelete=false`, independientemente de si el visitante está autenticado.

#### Scenario: Visitante sin sesión consulta una raid activa
- **WHEN** un cliente sin sesión consulta `GET /api/v1/raids/{id}` de una raid activa
- **THEN** el sistema responde HTTP 200 con la raid, `confirmedByMe=false` y `canDelete=false`

#### Scenario: Usuario autenticado consulta el detalle público
- **WHEN** un usuario autenticado consulta `GET /api/v1/raids/{id}` por la ruta pública
- **THEN** el sistema responde HTTP 200 con `confirmedByMe=false` y `canDelete=false`, sin reflejar su confirmación ni su rol de creador

### Requirement: El detalle público solo muestra raids activas
El sistema SHALL responder 404 al detalle público cuando la raid no existe o ya no está dentro de su ventana activa (20 minutos desde su hora establecida).

#### Scenario: Detalle de raid inexistente
- **WHEN** un cliente consulta `GET /api/v1/raids/{id}` con un id que no existe
- **THEN** el sistema responde HTTP 404

#### Scenario: Detalle de raid ya inactiva
- **WHEN** un cliente consulta `GET /api/v1/raids/{id}` de una raid cuya ventana activa ya terminó
- **THEN** el sistema responde HTTP 404

### Requirement: Página de compartir con OpenGraph
El sistema SHALL servir en `GET /r/{id}` una página HTML con metadatos OpenGraph de la raid activa: título y descripción con los datos de la raid y `og:image` con el sprite del jefe (shiny si la raid es shiny, si no el sprite normal), que redirige a la vista pública de la SPA.

#### Scenario: Página de compartir de una raid shiny
- **WHEN** un crawler o un navegador consulta `GET /r/{id}` de una raid activa con `bossShiny=true` y sprite shiny disponible
- **THEN** el sistema responde HTML con `og:image` apuntando al sprite shiny y una redirección a la vista pública de la raid

#### Scenario: Página de compartir de una raid normal
- **WHEN** un crawler o un navegador consulta `GET /r/{id}` de una raid activa sin shiny
- **THEN** el sistema responde HTML con `og:image` apuntando al sprite normal y una redirección a la vista pública de la raid

### Requirement: Página de compartir de raid inexistente o inactiva
El sistema SHALL responder 404 en `GET /r/{id}` cuando la raid no existe o ya no está activa, sin generar metadatos de una raid inexistente.

#### Scenario: Compartir una raid inexistente
- **WHEN** un cliente consulta `GET /r/{id}` con un id que no existe
- **THEN** el sistema responde HTTP 404

#### Scenario: Compartir una raid ya inactiva
- **WHEN** un cliente consulta `GET /r/{id}` de una raid cuya ventana activa ya terminó
- **THEN** el sistema responde HTTP 404
