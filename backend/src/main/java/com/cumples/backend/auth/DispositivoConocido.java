package com.cumples.backend.auth;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un navegador desde el que la cuenta ya ha entrado (guardamos el hash de su identificador). */
@Entity
@Table(name = "dispositivo_conocido")
public class DispositivoConocido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_id", nullable = false)
    private Long adminId;

    @Column(nullable = false, length = 64)
    private String hash;

    @Column(length = 100)
    private String descripcion;

    @Column(name = "primera_vez", nullable = false)
    private Instant primeraVez;

    @Column(name = "ultima_vez", nullable = false)
    private Instant ultimaVez;

    protected DispositivoConocido() { }

    public DispositivoConocido(Long adminId, String hash, String descripcion, Instant ahora) {
        this.adminId = adminId;
        this.hash = hash;
        this.descripcion = descripcion;
        this.primeraVez = ahora;
        this.ultimaVez = ahora;
    }

    public void usado(Instant ahora) { this.ultimaVez = ahora; }
}
