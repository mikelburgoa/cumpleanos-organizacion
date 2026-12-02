package com.cumples.backend.admin;

import java.time.Duration;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Cuenta de administración. Guarda el hash BCrypt de la contraseña, los fallos seguidos para el
 * bloqueo temporal y el momento del último cambio de credenciales: los tokens emitidos antes dejan de valer.
 */
@Entity
@Table(name = "admin_usuario")
public class AdminUsuario {

    public static final int MAX_INTENTOS = 5;
    public static final Duration DURACION_BLOQUEO = Duration.ofMinutes(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;

    @Column(name = "bloqueado_hasta")
    private Instant bloqueadoHasta;

    @Column(name = "ultimo_acceso")
    private Instant ultimoAcceso;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    /** Los tokens emitidos antes de este momento ya no valen (se guarda al segundo, como los tokens). */
    @Column(name = "credenciales_cambiadas_en")
    private Instant credencialesCambiadasEn;

    protected AdminUsuario() { }

    public AdminUsuario(String email, String nombre, String passwordHash, Instant ahora) {
        this.email = email.strip().toLowerCase();
        this.nombre = nombre;
        this.passwordHash = passwordHash;
        this.creadoEn = ahora;
    }

    public boolean estaBloqueado(Instant ahora) {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
    }

    public void registrarFallo(Instant ahora) {
        intentosFallidos++;
        if (intentosFallidos >= MAX_INTENTOS) {
            bloqueadoHasta = ahora.plus(DURACION_BLOQUEO);
            intentosFallidos = 0;
        }
    }

    public void registrarAcceso(Instant ahora) {
        intentosFallidos = 0;
        bloqueadoHasta = null;
        ultimoAcceso = ahora;
    }

    /** Nueva contraseña: desbloquea la cuenta e invalida las sesiones anteriores. */
    public void cambiarPassword(String nuevoHash, Instant ahora) {
        this.passwordHash = nuevoHash;
        this.intentosFallidos = 0;
        this.bloqueadoHasta = null;
        this.credencialesCambiadasEn = ahora.truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
    }

    public boolean tokenVigente(Instant emitidoEn) {
        return credencialesCambiadasEn == null || (emitidoEn != null && !emitidoEn.isBefore(credencialesCambiadasEn));
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getNombre() { return nombre; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getUltimoAcceso() { return ultimoAcceso; }
    public Instant getCredencialesCambiadasEn() { return credencialesCambiadasEn; }
}
