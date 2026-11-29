package com.cumples.backend.solicitud;

import java.time.LocalDate;

/** Se publica al guardar una solicitud. Lleva una copia de los datos, no la entidad. */
public record SolicitudCreadaEvent(Long id, LocalDate fecha, Franja franja, String nombre, String email,
                                   String telefono, String idioma, String mensaje,
                                   Integer ninos, String servicios, Integer precioAproximado) { }
