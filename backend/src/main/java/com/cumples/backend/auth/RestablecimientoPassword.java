package com.cumples.backend.auth;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un enlace de "he olvidado la contraseña": de un solo uso y con caducidad. */
@Entity
@Table(name = "restablecimiento_password")
public class RestablecimientoPassword {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_id", nullable = false)
    private Long adminId;

    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    protected RestablecimientoPassword() { }

    public RestablecimientoPassword(Long adminId, String tokenHash, Instant ahora, Instant expiraEn) {
        this.adminId = adminId;
        this.tokenHash = tokenHash;
        this.creadoEn = ahora;
        this.expiraEn = expiraEn;
    }

    public boolean caducado(Instant ahora) { return !expiraEn.isAfter(ahora); }
    public Long getAdminId() { return adminId; }
}
