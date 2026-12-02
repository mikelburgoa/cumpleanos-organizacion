package com.cumples.backend.opinion;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una invitación a opinar y, cuando la familia responde, su opinión. Estados en {@link EstadoOpinion}. */
@Entity
@Table(name = "opinion")
public class Opinion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    @Column(name = "solicitud_id")
    private Long solicitudId;

    @Column(name = "nombre_invitado", nullable = false, length = 100)
    private String nombreInvitado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoOpinion estado = EstadoOpinion.INVITADA;

    @Column(length = 100)
    private String autor;

    @Column(length = 1000)
    private String texto;

    private Integer estrellas;

    @Column(length = 2)
    private String idioma;

    @Column(name = "invitada_en", nullable = false)
    private Instant invitadaEn;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    @Column(name = "enviada_en")
    private Instant enviadaEn;

    @Column(name = "consentimiento_en")
    private Instant consentimientoEn;

    protected Opinion() { }

    public Opinion(String tokenHash, Long solicitudId, String nombreInvitado, Instant ahora, Instant expiraEn) {
        this.tokenHash = tokenHash;
        this.solicitudId = solicitudId;
        this.nombreInvitado = nombreInvitado;
        this.invitadaEn = ahora;
        this.expiraEn = expiraEn;
    }

    /** El enlace solo vale una vez y antes de caducar. */
    public boolean admiteRespuesta(Instant ahora) {
        return estado == EstadoOpinion.INVITADA && expiraEn.isAfter(ahora);
    }

    public void responder(String autor, String texto, int estrellas, String idioma, Instant ahora) {
        if (!admiteRespuesta(ahora)) throw new IllegalStateException("La invitación ya no admite respuesta");
        this.autor = autor;
        this.texto = texto;
        this.estrellas = estrellas;
        this.idioma = idioma;
        this.enviadaEn = ahora;
        this.consentimientoEn = ahora;
        this.estado = EstadoOpinion.PENDIENTE;
    }

    public void moderar(EstadoOpinion nuevo) {
        if (estado == EstadoOpinion.INVITADA) throw new IllegalStateException("Aún no hay opinión que moderar");
        this.estado = nuevo;
    }

    public Long getId() { return id; }
    public Long getSolicitudId() { return solicitudId; }
    public String getNombreInvitado() { return nombreInvitado; }
    public EstadoOpinion getEstado() { return estado; }
    public String getAutor() { return autor; }
    public String getTexto() { return texto; }
    public Integer getEstrellas() { return estrellas; }
    public String getIdioma() { return idioma; }
    public Instant getInvitadaEn() { return invitadaEn; }
    public Instant getExpiraEn() { return expiraEn; }
    public Instant getEnviadaEn() { return enviadaEn; }
}
