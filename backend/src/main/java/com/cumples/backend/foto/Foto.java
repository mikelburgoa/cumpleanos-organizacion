package com.cumples.backend.foto;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "foto")
public class Foto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 255)
    private String idPublico;

    @Column(nullable = false)
    private int ancho;

    @Column(nullable = false)
    private int alto;

    @Column(name = "alt_es", nullable = false, length = 200)
    private String altEs;

    @Column(name = "alt_ca", nullable = false, length = 200)
    private String altCa;

    @Column(name = "pie_es", length = 150)
    private String pieEs;

    @Column(name = "pie_ca", length = 150)
    private String pieCa;

    @Column(nullable = false)
    private int orden;

    @Column(nullable = false)
    private boolean visible = true;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn;

    protected Foto() { }

    public Foto(String idPublico, int ancho, int alto, Textos t, int orden, Instant ahora) {
        this.idPublico = idPublico;
        this.ancho = ancho;
        this.alto = alto;
        this.orden = orden;
        this.creadaEn = ahora;
        actualizar(t);
    }

    public void actualizar(Textos t) {
        this.altEs = t.altEs();
        this.altCa = t.altCa();
        this.pieEs = t.pieEs();
        this.pieCa = t.pieCa();
    }

    public void setVisible(boolean visible) { this.visible = visible; }
    public void setOrden(int orden) { this.orden = orden; }

    public Long getId() { return id; }
    public String getIdPublico() { return idPublico; }
    public int getAncho() { return ancho; }
    public int getAlto() { return alto; }
    public String getAltEs() { return altEs; }
    public String getAltCa() { return altCa; }
    public String getPieEs() { return pieEs; }
    public String getPieCa() { return pieCa; }
    public int getOrden() { return orden; }
    public boolean isVisible() { return visible; }

    public record Textos(String altEs, String altCa, String pieEs, String pieCa) { }
}
