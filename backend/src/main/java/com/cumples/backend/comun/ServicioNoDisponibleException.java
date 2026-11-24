package com.cumples.backend.comun;

/** 503: depende de un servicio externo que no está configurado o no responde. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String codigo) { super(codigo); }
}
