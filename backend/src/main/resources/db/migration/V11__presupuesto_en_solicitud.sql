-- Lo que la familia marcó al pedir presupuesto: niños, servicios y el precio aproximado (calculado en el servidor).
-- No son datos personales: se conservan tras anonimizar para las estadísticas.
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS ninos              INTEGER;
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS servicios          VARCHAR(500);
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS precio_aproximado  INTEGER;
