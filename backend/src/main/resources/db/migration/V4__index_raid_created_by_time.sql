-- Índice compuesto para el límite de publicación por usuario
-- (change close-backend-minor-findings, hallazgo 11 del informe 2026-12-18).
-- countByCreatedByAndRaidTimeAfter filtra por created_by + raid_time; sin este
-- índice la consulta escaneaba toda la tabla raid. ADDITIVE: no cambia datos
-- ni el esquema lógico, solo añade el índice.

CREATE INDEX idx_raid_created_by_time ON raid (created_by, raid_time);