package com.cumples.backend.calendario;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un festivo oficial que ya se bloqueó automáticamente (para no volver a bloquearlo si se libera). */
@Entity
@Table(name = "festivo_importado")
public class FestivoImportado {

    @Id
    private LocalDate fecha;

    @Column(length = 100)
    private String nombre;

    @Column(name = "importado_en", nullable = false)
    private Instant importadoEn;

    protected FestivoImportado() { }

    public LocalDate getFecha() { return fecha; }
    public String getNombre() { return nombre; }

    public FestivoImportado(LocalDate fecha, String nombre, Instant ahora) {
        this.fecha = fecha;
        this.nombre = nombre;
        this.importadoEn = ahora;
    }
}
