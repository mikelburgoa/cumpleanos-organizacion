-- Momento en que se cambió la contraseña por última vez. Los tokens emitidos antes
-- dejan de valer: si alguien tenía una sesión robada, cambiar la contraseña la cierra.
ALTER TABLE admin_usuario ADD COLUMN IF NOT EXISTS credenciales_cambiadas_en TIMESTAMP(6) WITH TIME ZONE;
