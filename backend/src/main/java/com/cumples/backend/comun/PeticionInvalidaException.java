package com.cumples.backend.comun;

/** 400: la petición no tiene sentido (formato, rango…). El mensaje es un código para el frontend. */
public class PeticionInvalidaException extends RuntimeException {
    public PeticionInvalidaException(String codigo) { super(codigo); }
}
