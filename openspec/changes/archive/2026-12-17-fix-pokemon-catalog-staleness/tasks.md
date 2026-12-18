# Tasks

## 1. Test de regresión del refresco del catálogo

- [x] 1.1 Añadir a `PokemonRepositoryImplTest` un scenario de refresco: el loader mockeado devuelve primero el catálogo original y después uno modificado (simulando el reemplazo atómico que hace el refresco asíncrono), y el repositorio debe servir el catálogo modificado en `findById`, `findAll` y `findAllBySearch`. El scenario debe fallar con la implementación actual (el repositorio sirve la lista capturada en el constructor). Verificación: `mvn -q test -Dtest=PokemonRepositoryImplTest` en `backend/` muestra el nuevo test en fallo.

## 2. Arreglo de la propagación del catálogo

- [x] 2.1 Modificar `PokemonRepositoryImpl` para que guarde la referencia a `PokemonDataLoader` y lea el catálogo vigente en cada operación (`dataLoader.getPokemons()`) en `findAll`, `findAllBySearch` y `findById`, eliminando la lista capturada en el constructor. Verificación: `mvn -q test -Dtest=PokemonRepositoryImplTest` en `backend/` queda en verde con el nuevo scenario pasando.

## 3. Verificación de integración

- [x] 3.1 La suite completa del backend queda en verde: `mvn -B test` en `backend/` (el change no altera ningún otro comportamiento; todos los tests existentes pasan tal cual).