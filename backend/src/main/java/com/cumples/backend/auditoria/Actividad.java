package com.cumples.backend.auditoria;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "actividad_admin")
public class Actividad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant momento;

    @Column(name = "admin_id")
    private Long adminId;

    @Column(nullable = false, length = 40)
    private String accion;

    @Column(length = 300)
    private String detalle;

    @Column(length = 64)
    private String ip;

    protected Actividad() { }

    public Actividad(Instant momento, Long adminId, String accion, String detalle, String ip) {
        this.momento = momento;
        this.adminId = adminId;
        this.accion = accion;
        this.detalle = detalle;
        this.ip = ip;
    }

    public Long getId() { return id; }
    public Instant getMomento() { return momento; }
    public Long getAdminId() { return adminId; }
    public String getAccion() { return accion; }
    public String getDetalle() { return detalle; }
    public String getIp() { return ip; }
}
