package com.cumples.backend.opinion;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Tokens de invitación: 32 bytes aleatorios de un generador criptográfico (imposibles de adivinar).
 * En la base de datos solo guardamos su SHA-256: si alguien la roba, no puede usar los enlaces.
 */
public final class TokenInvitacion {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private TokenInvitacion() { }

    public static String nuevo() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Formato esperado: 43 caracteres Base64 URL. Filtra basura antes de tocar la base de datos. */
    public static boolean formatoValido(String token) {
        return token != null && token.matches("^[A-Za-z0-9_-]{43}$");
    }
}
