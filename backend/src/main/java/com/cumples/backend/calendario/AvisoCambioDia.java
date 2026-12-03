package com.cumples.backend.calendario;

import java.time.YearMonth;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;

/**
 * Oyente de JPA de {@link DiaBloqueado}: cada vez que un día se bloquea o se libera, por el camino
 * que sea (confirmar o cancelar una fiesta, borrar una solicitud, bloqueo manual, festivos…),
 * publica {@link CalendarioCambiadoEvent}. Así ningún servicio tiene que acordarse de avisar.
 * Spring Boot hace que Hibernate cree este oyente como un componente con sus dependencias.
 * Los borrados masivos con consulta (limpieza de días de hace más de un año) no pasan por aquí,
 * y no hace falta: son días pasados que nadie puede reservar.
 */
@Component
public class AvisoCambioDia {

    private final ApplicationEventPublisher eventos;

    public AvisoCambioDia(ApplicationEventPublisher eventos) {
        this.eventos = eventos;
    }

    @PostPersist
    @PostRemove
    void alCambiar(DiaBloqueado dia) {
        eventos.publishEvent(new CalendarioCambiadoEvent(YearMonth.from(dia.getFecha())));
    }
}
