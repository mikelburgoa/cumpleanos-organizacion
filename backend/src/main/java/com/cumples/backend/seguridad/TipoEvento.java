package com.cumples.backend.seguridad;

/**
 * Tipos de evento de seguridad.
 * <ul>
 *   <li>ataque: cuenta para la alerta de «posible ataque» (muchos en poco tiempo).</li>
 *   <li>porDetalle: si es false, todos los eventos de una IP en el mismo minuto van a una sola fila
 *       (el detalle guarda el último ejemplo). Así un escáner que prueba mil rutas no genera mil filas.</li>
 * </ul>
 */
public enum TipoEvento {
    /** El limitador cortó a una IP (429): spam del formulario o fuerza bruta. */
    LIMITE_SUPERADO(true, true),
    /** Login con email desconocido, contraseña incorrecta o cuenta bloqueada. */
    LOGIN_FALLIDO(true, true),
    /** Token con firma o formato no válidos: alguien intenta colarse en el panel. */
    TOKEN_FALSO(true, true),
    /** Token caducado: lo normal cuando una sesión pasa de 8 horas. */
    TOKEN_CADUCADO(false, true),
    /** Ruta que no existe o no está permitida (/wp-admin, /.env…): escáneres automáticos. */
    RUTA_NO_PERMITIDA(false, false),
    /** Enlace de recuperación de contraseña inventado o caducado. */
    ENLACE_RECUPERACION_INVALIDO(true, true),
    /** Cualquier error (nivel ERROR) de la aplicación. */
    ERROR_APLICACION(false, true),
    /** Llegaron tantos eventos distintos en un minuto que no se guardaron todos. */
    EVENTOS_DESCARTADOS(true, true);

    private final boolean ataque;
    private final boolean porDetalle;

    TipoEvento(boolean ataque, boolean porDetalle) {
        this.ataque = ataque;
        this.porDetalle = porDetalle;
    }

    public boolean ataque() { return ataque; }
    public boolean porDetalle() { return porDetalle; }
}
