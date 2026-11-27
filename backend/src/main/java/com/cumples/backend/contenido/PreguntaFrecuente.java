package com.cumples.backend.contenido;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "pregunta_frecuente")
public class PreguntaFrecuente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int orden;

    @Column(name = "pregunta_es", nullable = false, length = 200)
    private String preguntaEs;

    @Column(name = "respuesta_es", nullable = false, length = 1500)
    private String respuestaEs;

    @Column(name = "pregunta_ca", nullable = false, length = 200)
    private String preguntaCa;

    @Column(name = "respuesta_ca", nullable = false, length = 1500)
    private String respuestaCa;

    protected PreguntaFrecuente() { }

    public PreguntaFrecuente(int orden, String preguntaEs, String respuestaEs, String preguntaCa, String respuestaCa) {
        this.orden = orden;
        this.preguntaEs = preguntaEs;
        this.respuestaEs = respuestaEs;
        this.preguntaCa = preguntaCa;
        this.respuestaCa = respuestaCa;
    }

    public String getPreguntaEs() { return preguntaEs; }
    public String getRespuestaEs() { return respuestaEs; }
    public String getPreguntaCa() { return preguntaCa; }
    public String getRespuestaCa() { return respuestaCa; }
}
