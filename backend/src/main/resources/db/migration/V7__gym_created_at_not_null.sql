-- `gym.created_at` deja de admitir NULL y pasa a tener la fecha del sistema por
-- defecto.
--
-- El catálogo precargado por V2/V5 se insertó sin fecha: la columna se añadió
-- después (V6) como nullable, de modo que las filas sembradas quedaron con
-- `created_at` NULL. PostgreSQL coloca los NULL primero en un orden DESC, así
-- que `ORDER BY created_at DESC` —el orden del panel de administración— situaba
-- todo el catálogo sembrado delante de los gimnasios recién creados y estos no
-- llegaban nunca a la primera página.
--
-- Se siembran las filas existentes con la fecha del sistema, se fija el DEFAULT
-- para las inserciones futuras y se marca la columna NOT NULL.

UPDATE gym SET created_at = now() WHERE created_at IS NULL;

ALTER TABLE gym ALTER COLUMN created_at SET DEFAULT now();

ALTER TABLE gym ALTER COLUMN created_at SET NOT NULL;