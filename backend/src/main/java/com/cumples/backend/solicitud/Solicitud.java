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
/**
 * Petición de presupuesto de una familia. Sus estados están en {@link EstadoSolicitud}.
 * Pasados 12 meses de la fiesta (3 si se descartó), {@link com.cumples.backend.privacidad.LimpiezaDatos}
 * borra los datos personales y deja solo fecha, franja y estado para las estadísticas.
 */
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

    /** Cuándo se le pidió la opinión y por dónde (EMAIL o WHATSAPP). */
    @Column(name = "opinion_pedida_en")
    private Instant opinionPedidaEn;

    @Column(name = "opinion_canal", length = 10)
    private String opinionCanal;

    /** Cuándo se avisó a la organizadora de que ya podía pedirla (para no avisar dos veces). */
    @Column(name = "aviso_opinion_en")
    private Instant avisoOpinionEn;

    /** Presupuesto aproximado: niños, servicios elegidos (nombres en castellano) y precio calculado en el servidor. */
    private Integer ninos;

    @Column(length = 500)
    private String servicios;

    @Column(name = "precio_aproximado")
    private Integer precioAproximado;

    /** Notas internas de la organizadora: no las ve la familia. */
    @Column(length = 2000)
    private String notas;

    protected Solicitud() { }

    /** Hash del recibo que se dio a la familia al enviarla (ver SolicitudService#estadoRecibo). */
    @Column(name = "recibo_hash", length = 64)
    private String reciboHash;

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

    public Instant getOpinionPedidaEn() { return opinionPedidaEn; }
    public String getOpinionCanal() { return opinionCanal; }
    public Instant getAvisoOpinionEn() { return avisoOpinionEn; }

    public void marcarOpinionPedida(String canal, Instant ahora) {
        this.opinionPedidaEn = ahora;
        this.opinionCanal = canal;
    }

    public void marcarAvisoOpinion(Instant ahora) { this.avisoOpinionEn = ahora; }

    public String getNotas() { return notas; }
    public Integer getNinos() { return ninos; }
    public String getServicios() { return servicios; }
    public Integer getPrecioAproximado() { return precioAproximado; }

    public void fijarRecibo(String hash) { this.reciboHash = hash; }
    public String getReciboHash() { return reciboHash; }

    public void fijarPresupuesto(Integer ninos, String servicios, Integer precioAproximado) {
        this.ninos = ninos;
        this.servicios = servicios;
        this.precioAproximado = precioAproximado;
    }

    public void cambiarNotas(String notas) {
        this.notas = notas == null || notas.isBlank() ? null : notas.strip();
    }

    /** Se le puede escribir: no está anonimizada y dejó algún contacto. */
    public boolean tieneContacto() { return email != null || telefono != null; }
}
