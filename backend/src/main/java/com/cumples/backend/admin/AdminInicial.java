package com.cumples.backend.admin;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea la primera cuenta de administración al arrancar, a partir de la configuración,
 * SOLO si todavía no existe ninguna. No hay registro público de administradoras.
 */
@Component
public class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);
    private static final int LONGITUD_MINIMA = 12;

    private final AdminUsuarioRepository admins;
    private final PasswordEncoder encoder;
    private final Clock reloj;
    private final String email;
    private final String nombre;
    private final String password;
    private final String passwordReset;

    public AdminInicial(AdminUsuarioRepository admins, PasswordEncoder encoder, Clock reloj,
                        @Value("${app.admin.email:}") String email,
                        @Value("${app.admin.nombre:Marta}") String nombre,
                        @Value("${app.admin.password-inicial:}") String password,
                        @Value("${app.admin.password-reset:}") String passwordReset) {
        this.admins = admins;
        this.encoder = encoder;
        this.reloj = reloj;
        this.email = email;
        this.nombre = nombre;
        this.password = password;
        this.passwordReset = passwordReset;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (admins.count() > 0) {
            restablecerSiSePide();
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            log.warn("No hay ninguna administradora. Define ADMIN_EMAIL y ADMIN_PASSWORD_INICIAL para crear la primera.");
            return;
        }
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            log.warn("ADMIN_PASSWORD_INICIAL no puede superar 72 bytes (límite de BCrypt). No se ha creado la administradora.");
            return;
        }
        if (password.length() < LONGITUD_MINIMA) {
            log.warn("ADMIN_PASSWORD_INICIAL debe tener al menos {} caracteres. No se ha creado la administradora.", LONGITUD_MINIMA);
            return;
        }
        admins.save(new AdminUsuario(email, nombre, encoder.encode(password), Instant.now(reloj)));
        log.info("Administradora inicial creada. Ya puedes borrar ADMIN_PASSWORD_INICIAL de la configuración.");
    }

    /**
     * Recuperación si se olvida la contraseña: quien tiene acceso a Render pone ADMIN_RESET_PASSWORD,
     * reinicia, entra con ella, la cambia desde el panel y borra la variable.
     */
    private void restablecerSiSePide() {
        if (passwordReset.isBlank()) return;
        if (email.isBlank()) {
            log.warn("ADMIN_RESET_PASSWORD está definida pero falta ADMIN_EMAIL: no se sabe a qué cuenta aplicarla.");
            return;
        }
        String problema = com.cumples.backend.auth.ReglasPassword.problema(passwordReset);
        if (problema != null) {
            log.warn("ADMIN_RESET_PASSWORD no es válida ({}). No se ha cambiado nada.", problema);
            return;
        }
        admins.findByEmailIgnoreCase(email.strip()).ifPresentOrElse(admin -> {
            // Si ya se aplicó en un arranque anterior, no se repite (no cerraría sesiones en cada reinicio)
            if (encoder.matches(passwordReset, admin.getPasswordHash())) return;
            admin.cambiarPassword(encoder.encode(passwordReset), Instant.now(reloj));
            admins.save(admin);
            log.warn("Contraseña restablecida con ADMIN_RESET_PASSWORD. Entra, cámbiala desde el panel y BORRA esa variable.");
        }, () -> log.warn("ADMIN_RESET_PASSWORD: no existe ninguna cuenta con ADMIN_EMAIL. No se ha cambiado nada."));
    }
}
