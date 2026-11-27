-- Pedir opinión desde cada solicitud (sin copiar enlaces a mano) y recordatorio diario.
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS opinion_pedida_en TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS opinion_canal     VARCHAR(10);
ALTER TABLE solicitud ADD COLUMN IF NOT EXISTS aviso_opinion_en  TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE solicitud ADD CONSTRAINT ck_solicitud_opinion_canal CHECK (opinion_canal IS NULL OR opinion_canal IN ('EMAIL', 'WHATSAPP'));
