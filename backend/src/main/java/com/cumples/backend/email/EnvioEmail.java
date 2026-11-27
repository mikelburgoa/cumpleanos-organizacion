package com.cumples.backend.email;

/** Envío de emails. Interfaz propia: si un día cambiamos de proveedor, solo cambia la implementación. */
public interface EnvioEmail {

    boolean enviar(String para, String asunto, String texto, String html);
}
