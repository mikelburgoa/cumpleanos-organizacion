package com.cumples.backend.contenido;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Precios orientativos: una sola fila (id = 1). */
@Entity
@Table(name = "tarifa")
public class Tarifa {

    @Id
    private Short id = 1;

    @Column(nullable = false)
    private boolean publicada;

    @Column(name = "precio_manana")
    private Integer precioManana;

    @Column(name = "precio_tarde")
    private Integer precioTarde;

    @Column(name = "precio_dia_completo")
    private Integer precioDiaCompleto;

    @Column(name = "precio_por_nino", nullable = false)
    private int precioPorNino;

    @Column(name = "ninos_incluidos", nullable = false)
    private int ninosIncluidos;

    @Column(name = "actualizada_en")
    private Instant actualizadaEn;

    protected Tarifa() { }

    public void cambiar(boolean publicada, Integer manana, Integer tarde, Integer diaCompleto, int porNino, int incluidos, Instant ahora) {
        this.publicada = publicada;
        this.precioManana = manana;
        this.precioTarde = tarde;
        this.precioDiaCompleto = diaCompleto;
        this.precioPorNino = porNino;
        this.ninosIncluidos = incluidos;
        this.actualizadaEn = ahora;
    }

    public boolean isPublicada() { return publicada; }
    public Integer getPrecioManana() { return precioManana; }
    public Integer getPrecioTarde() { return precioTarde; }
    public Integer getPrecioDiaCompleto() { return precioDiaCompleto; }
    public int getPrecioPorNino() { return precioPorNino; }
    public int getNinosIncluidos() { return ninosIncluidos; }
}
