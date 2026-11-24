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

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    static final String EMISOR = "festes-amb-marta";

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

    public AuthService(AdminUsuarioRepository admins, PasswordEncoder encoder, JwtEncoder jwtEncoder, Clock reloj,
                       @Value("${app.jwt.duracion-horas:8}") long horas) {
        this.admins = admins;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
        this.reloj = reloj;
        this.duracion = Duration.ofHours(horas);
        this.hashFicticio = encoder.encode("contraseña-que-nadie-usara-" + System.nanoTime());
    }

    /** Devuelve el token o lanza CredencialesInvalidasException. Mismo error para todo caso de fallo. */
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public Sesion login(String email, String password) {
        Instant ahora = Instant.now(reloj);
        AdminUsuario admin = admins.findByEmailIgnoreCase(email == null ? "" : email.strip()).orElse(null);

        if (password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new CredencialesInvalidasException(); // BCrypt no admite más de 72 bytes
        }
        if (admin == null) {
            encoder.matches(password, hashFicticio);
            throw new CredencialesInvalidasException();
        }
        if (admin.estaBloqueado(ahora)) {
            log.warn("Intento de acceso a una cuenta bloqueada (id {})", admin.getId());
            throw new CredencialesInvalidasException();
        }
        if (!encoder.matches(password, admin.getPasswordHash())) {
            admin.registrarFallo(ahora);
            log.warn("Contraseña incorrecta para la cuenta id {}", admin.getId());
            throw new CredencialesInvalidasException();
        }

        admin.registrarAcceso(ahora);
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
        log.info("Acceso correcto de la cuenta id {}", admin.getId());
        return new Sesion(token, expira, admin.getNombre());
    }

    public record Sesion(String token, Instant expiraEn, String nombre) { }
}
