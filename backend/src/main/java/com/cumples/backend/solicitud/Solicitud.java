package com.cumples.backend.solicitud;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitud", indexes = {
        @Index(name = "idx_solicitud_fecha", columnList = "fecha_evento"),
        @Index(name = "idx_solicitud_estado", columnList = "estado")
})
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_evento", nullable = false)
    private LocalDate fechaEvento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Franja franja;

    @Column(length = 2000)
    private String mensaje;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 254)
    private String email;

    @Column(length = 20)
    private String telefono;

    /** Idioma en el que escribió la familia, para responderle en el mismo. */
    @Column(nullable = false, length = 2)
    private String idioma;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado = EstadoSolicitud.NUEVA;

    /** Prueba del consentimiento (RGPD): cuándo aceptó la política de privacidad. */
    @Column(name = "privacidad_aceptada_en", nullable = false)
    private Instant privacidadAceptadaEn;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn;

    protected Solicitud() { }

    public Solicitud(LocalDate fechaEvento, Franja franja, String mensaje, String nombre,
                     String email, String telefono, String idioma, Instant ahora) {
        this.fechaEvento = fechaEvento;
        this.franja = franja;
        this.mensaje = mensaje;
        this.nombre = nombre;
        this.email = email;
        this.telefono = telefono;
        this.idioma = idioma;
        this.privacidadAceptadaEn = ahora;
        this.creadaEn = ahora;
    }

    public Long getId() { return id; }
    public LocalDate getFechaEvento() { return fechaEvento; }
    public Franja getFranja() { return franja; }
    public String getMensaje() { return mensaje; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getTelefono() { return telefono; }
    public String getIdioma() { return idioma; }
    public EstadoSolicitud getEstado() { return estado; }
    public Instant getPrivacidadAceptadaEn() { return privacidadAceptadaEn; }
    public Instant getCreadaEn() { return creadaEn; }

    public void cambiarEstado(EstadoSolicitud nuevo) { this.estado = nuevo; }
}
