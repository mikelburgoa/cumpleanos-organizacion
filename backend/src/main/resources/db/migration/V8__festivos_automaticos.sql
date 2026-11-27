-- Festivos oficiales que ya se han bloqueado solos una vez. Si la organizadora libera uno,
-- sigue aquí y no se vuelve a bloquear (así puede abrir un festivo concreto).
CREATE TABLE IF NOT EXISTS festivo_importado (
    fecha        DATE PRIMARY KEY,
    nombre       VARCHAR(100),
    importado_en TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

-- Días que quedaron bloqueados de fiestas cuya solicitud se borró (antes no se liberaban)
DELETE FROM dia_bloqueado WHERE solicitud_id IS NULL AND motivo = 'Fiesta confirmada';
