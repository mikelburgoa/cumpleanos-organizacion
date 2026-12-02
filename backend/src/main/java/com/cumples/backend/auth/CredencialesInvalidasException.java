package com.cumples.backend.auth;

/**
 * Login no válido. Al cliente siempre le llega lo mismo («credenciales_invalidas»), sin pistas;
 * el motivo real solo va al registro de seguridad.
 */
public class CredencialesInvalidasException extends RuntimeException {

    private final String motivo;

    public CredencialesInvalidasException() { this(null); }

    public CredencialesInvalidasException(String motivo) {
        super("credenciales_invalidas");
        this.motivo = motivo;
    }

    public String getMotivo() { return motivo; }
}
