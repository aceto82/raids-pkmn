-- Perfil opcional del usuario autenticado (change add-user-profile).
-- Un registro por cuenta de Keycloak, asociado a su `sub` (identificador
-- inmutable del ID token); el `preferred_username` es mutable y no sirve de
-- clave. La ciudad de preferencia y el equipo son opcionales: NULL = sin
-- definir. No hay FK a ninguna tabla: Keycloak es un sistema externo.
CREATE TABLE user_profile (
    keycloak_subject VARCHAR(255) PRIMARY KEY,
    preferred_city   VARCHAR(100),
    team             VARCHAR(10),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
