-- Recibo de la familia: al enviar la solicitud, su navegador recibe un código aleatorio y aquí
-- solo se guarda su hash (SHA-256). Con él, la página de presupuesto comprueba si su solicitud
-- sigue en pie y deja de marcar el día como «pendiente» si se descarta o se elimina.
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS recibo_hash VARCHAR(64);
CREATE UNIQUE INDEX IF NOT EXISTS uq_solicitud_recibo ON solicitud (recibo_hash);
