-- Notas internas de la organizadora en cada solicitud (solo se ven en el panel).
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS notas VARCHAR(2000);
