package com.cumples.backend.contenido;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tarifa_extra")
public class TarifaExtra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int orden;

    @Column(name = "nombre_es", nullable = false, length = 60)
    private String nombreEs;

    @Column(name = "nombre_ca", nullable = false, length = 60)
    private String nombreCa;

    @Column(nullable = false)
    private int precio;

    protected TarifaExtra() { }

    public TarifaExtra(int orden, String nombreEs, String nombreCa, int precio) {
        this.orden = orden;
        this.nombreEs = nombreEs;
        this.nombreCa = nombreCa;
        this.precio = precio;
    }

    public String getNombreEs() { return nombreEs; }
    public String getNombreCa() { return nombreCa; }
    public int getPrecio() { return precio; }
}
