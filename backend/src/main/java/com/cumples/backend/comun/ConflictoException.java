package com.cumples.backend.comun;

/** 409: la petición es válida pero choca con el estado actual (p. ej. día ya ocupado). */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String codigo) { super(codigo); }
}
