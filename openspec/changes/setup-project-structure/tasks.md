## 1. Manifest

- [x] 1.1 Create `agents.md` at repo root documenting the app (backend Java 21 + Spring Boot 4, frontend Angular 22, purpose: generate formatted raid text to copy to clipboard and share to convoke players) and verify it describes both stacks and the purpose
- [x] 1.2 Confirm `agents.md` exists and covers the backend stack, frontend stack, and application purpose per the Project Structure spec

## 2. Backend Scaffold

- [x] 2.1 Create `backend/` directory with a Spring Boot 4 project targeting Java 21 (e.g. `pom.xml` with java.version 21 and spring-boot parent 4.x) and verify the build file declares the stack
- [x] 2.2 Verify backend builds: run the backend build command (e.g. `mvn -q compile` or `./mvnw -q compile`) and confirm it completes and targets Java 21 / Spring Boot 4

## 3. Frontend Scaffold

- [x] 3.1 Create `frontend/` directory with an Angular 22 project (e.g. `angular.json` and `package.json` declaring Angular 22) and verify the build config targets Angular 22
- [x] 3.2 Verify frontend installs/builds: run `pnpm install` (or `npx ng build`) in `frontend/` and confirm the project is recognized as an Angular 22 app

## 4. Deploy Script

- [x] 4.1 Create executable `deploy.sh` at repo root that accepts `backend`, `frontend`, or `all` as target and deploys the selected part(s), verifying each branch works
- [x] 4.2 Verify `deploy.sh` with no argument or an unsupported target prints usage and exits with a non-zero exit code
- [x] 4.3 Verify end-to-end: run `deploy.sh backend`, `deploy.sh frontend`, and `deploy.sh all` and confirm each deploys only the intended target(s)
