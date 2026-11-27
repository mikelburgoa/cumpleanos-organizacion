-- Precios por servicio: cada servicio es fijo (piñata) o por niño (merienda).
-- El "por niño" general deja de usarse: ahora va en cada servicio.
ALTER TABLE tarifa_extra ADD COLUMN IF NOT EXISTS por_nino BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE tarifa DROP COLUMN IF EXISTS precio_por_nino;
ALTER TABLE tarifa DROP COLUMN IF EXISTS ninos_incluidos;
