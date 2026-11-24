package com.cumples.backend.auth;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Tokens JWT firmados con HMAC-SHA256 y una clave secreta que solo conoce el servidor.
 * Quien no tenga la clave no puede fabricar ni modificar un token válido.
 */
@Configuration
public class ConfiguracionJwt {

    private static final int BYTES_MINIMOS = 32; // 256 bits, lo que exige HS256

    @Bean
    SecretKey claveJwt(@Value("${app.jwt.secreto}") String secretoBase64) {
        byte[] bytes = Base64.getDecoder().decode(secretoBase64.strip());
        if (bytes.length < BYTES_MINIMOS) {
            throw new IllegalStateException("JWT_SECRETO debe tener al menos 32 bytes (en Base64)");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey claveJwt) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(claveJwt).macAlgorithm(MacAlgorithm.HS256).build();
        // Además de firma y caducidad, comprobamos que el token lo emitimos nosotros
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(AuthService.EMISOR));
        return decoder;
    }

    /** BCrypt con coste 12: lento a propósito para que probar contraseñas sea caro. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
