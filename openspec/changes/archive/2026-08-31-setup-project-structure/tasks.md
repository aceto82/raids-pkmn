## 1. Manifiesto

- [x] 1.1 Crear `agents.md` en la raíz del repo documentando la app (backend Java 21 + Spring Boot 4, frontend Angular 22, propósito: generar texto formateado de raid para copiar al portapapeles y compartir para convocar jugadores) y verificar que describe ambos stacks y el propósito
- [x] 1.2 Confirmar que `agents.md` existe y cubre el stack del backend, el stack del frontend y el propósito de la aplicación según la spec de Project Structure

## 2. Scaffolding del backend

- [x] 2.1 Crear el directorio `backend/` con un proyecto Spring Boot 4 apuntando a Java 21 (p. ej. `pom.xml` con java.version 21 y parent spring-boot 4.x) y verificar que el archivo de build declara el stack
- [x] 2.2 Verificar que el backend compila: ejecutar el comando de build del backend (p. ej. `mvn -q compile` o `./mvnw -q compile`) y confirmar que completa y apunta a Java 21 / Spring Boot 4

## 3. Scaffolding del frontend

- [x] 3.1 Crear el directorio `frontend/` con un proyecto Angular 22 (p. ej. `angular.json` y `package.json` declarando Angular 22) y verificar que la configuración de build apunta a Angular 22
- [x] 3.2 Verificar que el frontend instala/compila: ejecutar `pnpm install` (o `npx ng build`) en `frontend/` y confirmar que el proyecto se reconoce como una app Angular 22

## 4. Script de despliegue

- [x] 4.1 Crear `deploy.sh` ejecutable en la raíz del repo que acepta `backend`, `frontend` o `all` como target y despliega la(s) parte(s) seleccionada(s), verificando que cada rama funciona
- [x] 4.2 Verificar que `deploy.sh` sin argumento o con un target no soportado imprime el uso y sale con un código de salida distinto de cero
- [x] 4.3 Verificar end-to-end: ejecutar `deploy.sh backend`, `deploy.sh frontend` y `deploy.sh all` y confirmar que cada uno despliega solo el(s) target(s) previsto(s)