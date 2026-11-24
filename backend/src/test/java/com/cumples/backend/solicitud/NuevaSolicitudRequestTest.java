package com.cumples.backend.solicitud;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class NuevaSolicitudRequestTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void iniciar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    private static NuevaSolicitudRequest valida() {
        return new NuevaSolicitudRequest(LocalDate.now().plusDays(10), Franja.TARDE, "Cumple 6 años, dinosaurios",
                "Laura", null, "600111222", true, "es", null);
    }

    private Set<String> camposConError(NuevaSolicitudRequest r) {
        return validador.validate(r).stream().map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void unaSolicitudCorrectaNoTieneErrores() {
        assertThat(camposConError(valida())).isEmpty();
    }

    @Test
    void sinEmailNiTelefonoFallaElContacto() {
        var r = new NuevaSolicitudRequest(LocalDate.now().plusDays(10), Franja.TARDE, "Cumple 6 años, dinosaurios",
                "Laura", null, null, true, "es", null);
        assertThat(camposConError(r)).contains("contactoPresente");
    }

    @Test
    void sinAceptarPrivacidadFalla() {
        var r = new NuevaSolicitudRequest(LocalDate.now().plusDays(10), Franja.TARDE, "Cumple 6 años, dinosaurios",
                "Laura", null, "600111222", false, "es", null);
        assertThat(camposConError(r)).contains("aceptaPrivacidad");
    }

    @Test
    void fechaPasadaYMensajeCortoFallan() {
        var r = new NuevaSolicitudRequest(LocalDate.now().minusDays(1), Franja.TARDE, "corto",
                "Laura", null, "600111222", true, "es", null);
        assertThat(camposConError(r)).contains("fecha", "mensaje");
    }

    @Test
    void telefonoConLetrasYEmailMalFormadoFallan() {
        var r = new NuevaSolicitudRequest(LocalDate.now().plusDays(10), Franja.TARDE, "Cumple 6 años, dinosaurios",
                "Laura", "no-es-un-email", "600-ABC", true, "es", null);
        assertThat(camposConError(r)).contains("email", "telefono");
    }

    @Test
    void idiomaSoloEsOCa() {
        var r = new NuevaSolicitudRequest(LocalDate.now().plusDays(10), Franja.TARDE, "Cumple 6 años, dinosaurios",
                "Laura", null, "600111222", true, "en", null);
        assertThat(camposConError(r)).contains("idioma");
    }

    @Test
    void elCampoTrampaDelataAUnBot() {
        var r = new NuevaSolicitudRequest(LocalDate.now().plusDays(10), Franja.TARDE, "Cumple 6 años, dinosaurios",
                "Laura", null, "600111222", true, "es", "http://spam.example");
        assertThat(r.esBot()).isTrue();
        assertThat(valida().esBot()).isFalse();
    }
}
