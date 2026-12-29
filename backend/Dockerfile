# syntax=docker/dockerfile:1

# Imagen de producción del backend (change add-production-docker-deployment).
# Multi-stage: compila el fat jar con Maven y lo ejecuta en un JRE 21 mínimo,
# como usuario no root. Los tests del backend NO corren aquí: los gatea
# backend-ci (algunos necesitan Docker y no tienen sentido dentro del build).

# ---- Etapa de build: fat jar ejecutable ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
# Capa de dependencias separada del código para aprovechar la caché de layers.
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp package -DskipTests

# ---- Etapa de runtime: JRE 21 Alpine, usuario no root ----
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /opt/app
COPY --from=build /build/target/*.jar app.jar
USER app
EXPOSE 8080
# La imagen Alpine no trae curl: el healthcheck usa el wget de busybox. El
# endpoint de Actuator es público (ver KeycloakSecurityConfig), así que la
# sonda no necesita sesión.
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=5 \
  CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
