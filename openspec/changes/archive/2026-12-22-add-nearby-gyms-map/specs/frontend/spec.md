# Spec Delta

## ADDED Requirements

### Requirement: Mapa de cercanía en el listado de gimnasios
Con el filtro «Cerca de mí» activo, la pantalla de lista de gimnasios SHALL mostrar
un mapa con la ubicación del usuario y los gimnasios de la página actual, con la
ubicación del usuario diferenciada visualmente de los gimnasios. El mapa SHALL
mostrarse abierto por defecto y SHALL poder ocultarse y volver a mostrarse con un
toggle, sin desactivar el filtro de cercanía.

#### Scenario: Mostrar el mapa al activar el filtro de cercanía
- **WHEN** el usuario activa «Cerca de mí» y concede el permiso de ubicación
- **THEN** la pantalla muestra el mapa con la ubicación del usuario y los gimnasios
  de la página actual, con el mapa visible

#### Scenario: Ubicación del usuario diferenciada
- **WHEN** el mapa está visible con el filtro de cercanía activo
- **THEN** la ubicación del usuario se muestra con un marcador visualmente
  diferenciado de los marcadores de los gimnasios

#### Scenario: Ocultar y mostrar el mapa con el toggle
- **WHEN** el usuario oculta el mapa con el toggle y luego lo muestra de nuevo
- **THEN** el mapa se oculta y se vuelve a mostrar sin desactivar el filtro de
  cercanía ni cambiar la lista de gimnasios

#### Scenario: El toggle solo existe con el filtro activo
- **WHEN** el filtro «Cerca de mí» no está activo
- **THEN** la pantalla no muestra el mapa ni el toggle para ocultarlo

#### Scenario: Desactivar el filtro oculta el mapa
- **WHEN** el usuario desactiva «Cerca de mí» con el filtro y el mapa activos
- **THEN** el mapa y su toggle desaparecen y el listado vuelve al estado sin
  filtro de distancia

### Requirement: Nombre del gimnasio al hacer clic en su marcador
En el mapa de cercanía, al hacer clic en el marcador de un gimnasio SHALL mostrarse
el nombre de ese gimnasio.

#### Scenario: Clic en un marcador de gimnasio
- **WHEN** el usuario hace clic en el marcador de un gimnasio en el mapa
- **THEN** se muestra el nombre del gimnasio marcado

#### Scenario: El mapa refleja la página actual
- **WHEN** el usuario pagina o cambia el radio con el filtro de cercanía activo
- **THEN** el mapa muestra los gimnasios de la página resultante, sin marcadores
  de gimnasios de páginas anteriores

#### Scenario: Sin resultados dentro del radio
- **WHEN** el filtro de cercanía está activo y la página no contiene gimnasios
- **THEN** el mapa, si está visible, muestra únicamente la ubicación del usuario
