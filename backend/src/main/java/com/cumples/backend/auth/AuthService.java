package com.cumples.backend.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.admin.AdminUsuario;
import com.cumples.backend.admin.AdminUsuarioRepository;
import com.cumples.backend.comun.PeticionInvalidaException;

/**
 * Login y cambio de contraseña del panel.
 * <ul>
 *   <li>Login con email y contraseña (BCrypt). Devuelve un JWT firmado que dura 8 horas.</li>
 *   <li>Todo fallo da el mismo error al cliente; el motivo real viaja en
 *       {@link CredencialesInvalidasException#getMotivo()} solo para el registro de seguridad.</li>
 *   <li>Tras {@value AdminUsuario#MAX_INTENTOS} fallos seguidos la cuenta se bloquea 15 minutos,
 *       salvo desde un navegador conocido con la contraseña correcta.</li>
 *   <li>Cambiar la contraseña invalida todas las sesiones anteriores.</li>
 * </ul>
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    static final String EMISOR = "festes-illes";

    private final AdminUsuarioRepository admins;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    private final Clock reloj;
    private final Duration duracion;
    /**
     * Hash de una contraseña cualquiera. Si el email no existe, comparamos contra él igualmente
     * para que la respuesta tarde lo mismo: así no se puede averiguar qué emails tienen cuenta.
     */
    private final String hashFicticio;
    private final ContrasenasFiltradas filtradas;
    private final DispositivoConocidoRepository conocidos;

    public AuthService(AdminUsuarioRepository admins, PasswordEncoder encoder, JwtEncoder jwtEncoder, Clock reloj,
                       ContrasenasFiltradas filtradas, DispositivoConocidoRepository conocidos,
                       @Value("${app.jwt.duracion-horas:8}") long horas) {
        this.filtradas = filtradas;
        this.conocidos = conocidos;
        this.admins = admins;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
        this.reloj = reloj;
        this.duracion = Duration.ofHours(horas);
        this.hashFicticio = encoder.encode("contraseña-que-nadie-usara-" + System.nanoTime());
    }

    /** Devuelve el token o lanza CredencialesInvalidasException. Mismo error para todo caso de fallo. */
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public Acceso login(String email, String password) {
        return login(email, password, null);
    }

    /**
     * Si la cuenta está bloqueada por fallos (que puede provocar cualquiera que sepa el email),
     * la contraseña correcta sigue valiendo desde un navegador donde ya se ha entrado antes:
     * así un atacante no puede dejar a la administradora fuera del panel, y para él el bloqueo sigue igual.
     * Solo cuenta el identificador aleatorio del navegador (no el User-Agent, que se puede inventar).
     */
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public Acceso login(String email, String password, String dispositivo) {
        Instant ahora = Instant.now(reloj);
        AdminUsuario admin = admins.findByEmailIgnoreCase(email == null ? "" : email.strip()).orElse(null);

        if (password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new CredencialesInvalidasException("contraseña demasiado larga"); // BCrypt no admite más de 72 bytes
        }
        if (admin == null) {
            encoder.matches(password, hashFicticio);
            throw new CredencialesInvalidasException("email desconocido");
        }
        if (admin.estaBloqueado(ahora) && !dispositivoConocido(admin, dispositivo)) {
            log.warn("Intento de acceso a una cuenta bloqueada (id {})", admin.getId());
            throw new CredencialesInvalidasException("cuenta bloqueada (id " + admin.getId() + ")");
        }
        if (!encoder.matches(password, admin.getPasswordHash())) {
            admin.registrarFallo(ahora);
            log.warn("Contraseña incorrecta para la cuenta id {}", admin.getId());
            throw new CredencialesInvalidasException("contraseña incorrecta (id " + admin.getId() + ")");
        }

        admin.registrarAcceso(ahora);
        log.info("Acceso correcto de la cuenta id {}", admin.getId());
        return new Acceso(emitir(admin, ahora), admin.getId(), admin.getEmail(), admin.getNombre());
    }

    /**
     * Cambia la contraseña. Pide la actual (por si alguien encuentra la sesión abierta) y cuenta
     * los fallos para el bloqueo. Devuelve una sesión nueva: las anteriores dejan de valer.
     */
    @Transactional(noRollbackFor = PeticionInvalidaException.class)
    public Sesion cambiarPassword(Long adminId, String actual, String nueva) {
        Instant ahora = Instant.now(reloj);
        AdminUsuario admin = admins.findById(adminId).orElseThrow(CredencialesInvalidasException::new);

        if (admin.estaBloqueado(ahora)) throw new PeticionInvalidaException("cuenta_bloqueada");
        if (actual == null || actual.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > ReglasPassword.BYTES_MAXIMOS
                || !encoder.matches(actual, admin.getPasswordHash())) {
            admin.registrarFallo(ahora);
            log.warn("Contraseña actual incorrecta al intentar cambiarla (cuenta id {})", admin.getId());
            throw new PeticionInvalidaException("password_actual_incorrecta");
        }
        String problema = ReglasPassword.problema(nueva);
        if (problema != null) throw new PeticionInvalidaException(problema);
        if (encoder.matches(nueva, admin.getPasswordHash())) throw new PeticionInvalidaException("password_igual");
        if (filtradas.filtrada(nueva)) throw new PeticionInvalidaException("password_filtrada");

        admin.cambiarPassword(encoder.encode(nueva), ahora);
        log.info("Contraseña cambiada (cuenta id {}); las sesiones anteriores quedan cerradas", admin.getId());
        return emitir(admin, admin.getCredencialesCambiadasEn());
    }

    private Sesion emitir(AdminUsuario admin, Instant ahora) {
        Instant expira = ahora.plus(duracion);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(String.valueOf(admin.getId()))
                .issuedAt(ahora)
                .expiresAt(expira)
                .claim("email", admin.getEmail())
                .claim("nombre", admin.getNombre())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new Sesion(token, expira, admin.getNombre());
    }

    private boolean dispositivoConocido(AdminUsuario admin, String dispositivo) {
        if (dispositivo == null || dispositivo.isBlank()) return false;
        return conocidos.findByAdminIdAndHash(admin.getId(), com.cumples.backend.opinion.TokenInvitacion.hash(dispositivo.strip())).isPresent();
    }

    public record Sesion(String token, Instant expiraEn, String nombre) { }

    /** Resultado interno del login: la sesión (lo único que se envía al navegador) y quién ha entrado. */
    public record Acceso(Sesion sesion, Long adminId, String email, String nombre) { }
}
