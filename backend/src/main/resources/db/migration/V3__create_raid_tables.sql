-- Tablas de raids convocadas y confirmaciones de asistencia
-- (change add-raid-persistence-and-realtime).
-- La aplicación escribe en estas tablas; gym y nivel siguen siendo catálogos de solo lectura.

CREATE TABLE raid (
    id                UUID             PRIMARY KEY,
    gym_id            UUID             NOT NULL REFERENCES gym (id),
    created_by        VARCHAR(255)     NOT NULL,
    boss_id           INT              NOT NULL,
    boss_name         VARCHAR(255)     NOT NULL,
    -- Tipos del jefe como CSV (p. ej. "fire,flying"); la lista tiene como máximo 2 elementos.
    boss_types        VARCHAR(100)     NOT NULL,
    boss_shiny        BOOLEAN          NOT NULL DEFAULT FALSE,
    boss_dark         BOOLEAN          NOT NULL DEFAULT FALSE,
    nivel_id          UUID             NOT NULL REFERENCES nivel (id),
    gym_color         VARCHAR(10)      NOT NULL,
    weather_boosted   BOOLEAN          NOT NULL DEFAULT FALSE,
    round             INT              NOT NULL,
    -- Confirmados registrados al publicar; las confirmaciones en la app se suman encima.
    initial_confirmed INT              NOT NULL,
    raid_time         TIMESTAMPTZ      NOT NULL,
    created_at        TIMESTAMPTZ      NOT NULL DEFAULT now()
);

CREATE TABLE raid_confirmation (
    raid_id      UUID         NOT NULL REFERENCES raid (id) ON DELETE CASCADE,
    username     VARCHAR(255) NOT NULL,
    confirmed_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (raid_id, username)
);

CREATE INDEX idx_raid_time ON raid (raid_time);
CREATE INDEX idx_raid_gym ON raid (gym_id);