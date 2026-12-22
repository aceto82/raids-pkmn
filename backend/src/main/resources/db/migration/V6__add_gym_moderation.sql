-- Moderación de gimnasios (change gym-moderation-backend): estado, autor y fecha.
-- Los gimnasios precargados por migraciones pasan a ACTIVO para que el catálogo
-- actual siga visible tras introducir los estados.

ALTER TABLE gym ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVO';
ALTER TABLE gym ADD COLUMN created_by VARCHAR(255);
ALTER TABLE gym ADD COLUMN created_at TIMESTAMP WITH TIME ZONE;

UPDATE gym SET status = 'ACTIVO';

CREATE INDEX idx_gym_status ON gym (status);
CREATE INDEX idx_gym_created_by_created_at ON gym (created_by, created_at);
