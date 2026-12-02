package com.cumples.backend.seguridad;

import java.time.Instant;

/** Eventos iguales (mismo tipo, IP y detalle) acumulados durante un minuto. Inmutable. */
public record Agregado(TipoEvento tipo, String ip, String detalle, Instant primera, Instant ultima, int veces) {

    static Agregado nuevo(TipoEvento tipo, String ip, String detalle, Instant ahora) {
        return new Agregado(tipo, ip, detalle, ahora, ahora, 1);
    }

    /** Una repetición más; el detalle pasa a ser el último (importa cuando no se agrupa por detalle). */
    Agregado sumar(String nuevoDetalle, Instant ahora) {
        return new Agregado(tipo, ip, nuevoDetalle, primera, ahora, veces == Integer.MAX_VALUE ? veces : veces + 1);
    }

    EventoSeguridad aEntidad() {
        return new EventoSeguridad(tipo, ip, detalle, primera, ultima, veces);
    }
}
