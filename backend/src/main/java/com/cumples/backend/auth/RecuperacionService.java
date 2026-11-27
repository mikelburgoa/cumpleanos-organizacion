package com.cumples.backend.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.admin.AdminUsuario;
import com.cumples.backend.admin.AdminUsuarioRepository;
import com.cumples.backend.comun.PeticionInvalidaException;
import com.cumples.backend.opinion.TokenInvitacion;

/**
 * "¿Has olvidado la contraseña?" por email, con las precauciones habituales:
 * <ul>
 *   <li>La respuesta es la misma exista o no el email (nadie puede averiguar qué cuentas hay).</li>
 *   <li>El enlace es aleatorio (256 bits), de un solo uso y caduca a los 30 minutos.</li>
 *   <li>En la base de datos solo se guarda su hash.</li>
 *   <li>Al cambiarla se cierran todas las sesiones abiertas y llega un email de aviso.</li>
 * </ul>
 * El email se envía después de guardar y en segundo plano, así la respuesta tarda lo mismo en los dos casos.
 */
@Service
public class RecuperacionService {

    static final Duration VALIDEZ = Duration.ofMinutes(30);
    private static final Logger log = LoggerFactory.getLogger(RecuperacionService.class);

    private final AdminUsuarioRepository admins;
    private final RestablecimientoPasswordRepository enlaces;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;
    private final String urlWeb;
    private final ContrasenasFiltradas filtradas;

    public RecuperacionService(AdminUsuarioRepository admins, RestablecimientoPasswordRepository enlaces,
                               PasswordEncoder encoder, ApplicationEventPublisher eventos, Clock reloj,
                               ContrasenasFiltradas filtradas, @Value("${app.web.url-publica}") String urlWeb) {
        this.filtradas = filtradas;
        this.admins = admins;
        this.enlaces = enlaces;
        this.encoder = encoder;
        this.eventos = eventos;
        this.reloj = reloj;
        this.urlWeb = urlWeb.replaceAll("/+$", "");
    }

    public record EnlaceSolicitado(String email, String nombre, String enlace) { }
    public record PasswordRestablecida(String email, String nombre) { }

    @Transactional
    public void solicitar(String email) {
        Instant ahora = Instant.now(reloj);
        admins.findByEmailIgnoreCase(email == null ? "" : email.strip()).ifPresentOrElse(admin -> {
            enlaces.borrarDeAdmin(admin.getId()); // solo vale el último enlace pedido
            String token = TokenInvitacion.nuevo();
            enlaces.save(new RestablecimientoPassword(admin.getId(), TokenInvitacion.hash(token), ahora, ahora.plus(VALIDEZ)));
            // El token va en el "#" de la URL: el navegador nunca lo envía a ningún servidor (ni aparece en sus logs)
            eventos.publishEvent(new EnlaceSolicitado(admin.getEmail(), admin.getNombre(), urlWeb + "/admin/restablecer#" + token));
            log.info("Enlace de recuperación creado (cuenta id {})", admin.getId());
        }, () -> log.info("Recuperación pedida para un email sin cuenta"));
    }

    @Transactional(noRollbackFor = PeticionInvalidaException.class)
    public Long restablecer(String token, String nueva) {
        Instant ahora = Instant.now(reloj);
        if (!TokenInvitacion.formatoValido(token)) throw new PeticionInvalidaException("enlace_invalido");
        RestablecimientoPassword r = enlaces.findByTokenHash(TokenInvitacion.hash(token))
                .orElseThrow(() -> new PeticionInvalidaException("enlace_invalido"));
        if (r.caducado(ahora)) {
            enlaces.delete(r);
            throw new PeticionInvalidaException("enlace_caducado");
        }
        String problema = ReglasPassword.problema(nueva);
        if (problema != null) throw new PeticionInvalidaException(problema); // el enlace sigue valiendo para reintentar
        if (filtradas.filtrada(nueva)) throw new PeticionInvalidaException("password_filtrada");

        AdminUsuario admin = admins.findById(r.getAdminId()).orElseThrow(() -> new PeticionInvalidaException("enlace_invalido"));
        admin.cambiarPassword(encoder.encode(nueva), ahora); // también desbloquea y cierra las sesiones abiertas
        enlaces.borrarDeAdmin(admin.getId());
        eventos.publishEvent(new PasswordRestablecida(admin.getEmail(), admin.getNombre()));
        log.info("Contraseña restablecida por email (cuenta id {})", admin.getId());
        return admin.getId();
    }
}
