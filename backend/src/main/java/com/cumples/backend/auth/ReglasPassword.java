package com.cumples.backend.auth;

import java.nio.charset.StandardCharsets;

/** Requisitos de las contraseñas del panel, iguales en el alta, el cambio y la recuperación. */
public final class ReglasPassword {

    public static final int LONGITUD_MINIMA = 12;
    /** BCrypt ignora todo lo que pase de 72 bytes, así que no lo admitimos. */
    public static final int BYTES_MAXIMOS = 72;

    private ReglasPassword() { }

    /** Devuelve el código del problema, o null si la contraseña es válida. */
    public static String problema(String password) {
        if (password == null || password.length() < LONGITUD_MINIMA) return "password_demasiado_corta";
        if (password.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS) return "password_demasiado_larga";
        if (password.isBlank() || !password.equals(password.strip())) return "password_espacios_extremos";
        return null;
    }
}
