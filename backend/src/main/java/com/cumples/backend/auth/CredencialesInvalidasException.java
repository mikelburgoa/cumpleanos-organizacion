package com.cumples.backend.auth;

public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException() { super("credenciales_invalidas"); }
}
