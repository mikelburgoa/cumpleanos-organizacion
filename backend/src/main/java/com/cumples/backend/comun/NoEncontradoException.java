package com.cumples.backend.comun;

/** 404: el recurso pedido no existe. */
public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException(String codigo) { super(codigo); }
}
