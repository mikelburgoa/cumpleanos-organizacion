package com.cumples.backend.solicitud;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Lo que envía el formulario público. Todo se valida aquí, en el servidor:
 * el frontend también valida, pero solo por comodidad del usuario.
 */
public record NuevaSolicitudRequest(
        @NotNull @Future LocalDate fecha,
        @NotNull Franja franja,
        @NotBlank @Size(min = 8, max = 1200) String mensaje,
        @NotBlank @Size(min = 2, max = 100) String nombre,
        @Email @Size(max = 254) String email,
        @Pattern(regexp = "^[+0-9 ()-]{6,20}$") String telefono,
        @AssertTrue Boolean aceptaPrivacidad,
        @Pattern(regexp = "^(es|ca)$") String idioma,
        /** Campo trampa: invisible para personas, los bots lo rellenan. */
        String web,
        /** Presupuesto aproximado (opcional): cuántos niños y qué servicios marcó. El precio lo calcula el servidor. */
        @Min(1) @Max(200) Integer ninos,
        @Size(max = 20) List<@Size(max = 60) String> servicios
) {

    /** Sin presupuesto (formularios antiguos y tests). */
    public NuevaSolicitudRequest(LocalDate fecha, Franja franja, String mensaje, String nombre, String email, String telefono,
                                 Boolean aceptaPrivacidad, String idioma, String web) {
        this(fecha, franja, mensaje, nombre, email, telefono, aceptaPrivacidad, idioma, web, null, null);
    }

    /** Hace falta al menos una forma de contactar. */
    @AssertTrue(message = "contacto_requerido")
    public boolean isContactoPresente() {
        return !vacio(email) || !vacio(telefono);
    }

    public boolean esBot() {
        return !vacio(web);
    }

    static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}
