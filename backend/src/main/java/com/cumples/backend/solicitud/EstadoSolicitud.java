package com.cumples.backend.solicitud;

/**
 * Ciclo de vida de una solicitud en el panel.
 * <ul>
 *   <li>NUEVA → CONTACTADA → CONFIRMADA: al confirmarla, su día se bloquea en el calendario público.</li>
 *   <li>REALIZADA: se marca sola cuando pasa la fecha de una fiesta confirmada; el día sigue ocupado.</li>
 *   <li>DESCARTADA: no sigue adelante; el día queda libre.</li>
 * </ul>
 */
public enum EstadoSolicitud { NUEVA, CONTACTADA, CONFIRMADA, REALIZADA, DESCARTADA }
