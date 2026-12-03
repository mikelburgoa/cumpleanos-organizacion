package com.cumples.backend.calendario;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Un día en el que no se aceptan más fiestas: porque ya hay una confirmada
 * o porque la organizadora lo ha bloqueado a mano (vacaciones, etc.).
 * Como solo se hace una fiesta al día, la propia fecha es la clave.
 */
@Entity
@Table(name = "dia_bloqueado")
@EntityListeners(AvisoCambioDia.class)
public class DiaBloqueado {

    @Id
    private LocalDate fecha;

    @Column(length = 200)
    private String motivo;

    /** Solicitud confirmada que ocupa el día (null si es un bloqueo manual). */
    @Column(name = "solicitud_id")
    private Long solicitudId;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn = Instant.now();

    protected DiaBloqueado() { }

    public DiaBloqueado(LocalDate fecha, String motivo, Long solicitudId) {
        this.fecha = fecha;
        this.motivo = motivo;
        this.solicitudId = solicitudId;
    }

    public LocalDate getFecha() { return fecha; }
    public String getMotivo() { return motivo; }
    public Long getSolicitudId() { return solicitudId; }
    public Instant getCreadoEn() { return creadoEn; }
}
