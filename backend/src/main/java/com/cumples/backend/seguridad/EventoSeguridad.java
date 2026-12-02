package com.cumples.backend.seguridad;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "evento_seguridad")
public class EventoSeguridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoEvento tipo;

    @Column(length = 64)
    private String ip;

    @Column(length = 300)
    private String detalle;

    @Column(nullable = false)
    private Instant primera;

    @Column(nullable = false)
    private Instant ultima;

    @Column(nullable = false)
    private int veces;

    protected EventoSeguridad() { }

    public EventoSeguridad(TipoEvento tipo, String ip, String detalle, Instant primera, Instant ultima, int veces) {
        this.tipo = tipo;
        this.ip = ip;
        this.detalle = detalle;
        this.primera = primera;
        this.ultima = ultima;
        this.veces = veces;
    }

    public Long getId() { return id; }
    public TipoEvento getTipo() { return tipo; }
    public String getIp() { return ip; }
    public String getDetalle() { return detalle; }
    public Instant getPrimera() { return primera; }
    public Instant getUltima() { return ultima; }
    public int getVeces() { return veces; }
}
