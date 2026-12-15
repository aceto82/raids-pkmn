-- Esquema de la base de datos de la aplicación (change migrate-gyms-to-postgres).
-- Catálogos de solo lectura: gimnasios y niveles de incursión.

CREATE TABLE gym (
    id        UUID             PRIMARY KEY,
    name      VARCHAR(255)     NOT NULL,
    address   VARCHAR(255)     NOT NULL,
    city      VARCHAR(100)     NOT NULL,
    latitude  DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL
);

CREATE TABLE nivel (
    id          UUID          PRIMARY KEY,
    descripcion VARCHAR(100)  NOT NULL,
    icono       VARCHAR(50)   NOT NULL,
    estado      VARCHAR(1)    NOT NULL,
    orden       INT           NOT NULL
);

CREATE INDEX idx_gym_city ON gym (city);
CREATE INDEX idx_nivel_estado ON nivel (estado);