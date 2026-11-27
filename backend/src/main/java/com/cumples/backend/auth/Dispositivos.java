package com.cumples.backend.auth;

import java.time.Clock;
import java.time.Instant;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.opinion.TokenInvitacion;

/**
 * Detecta entradas desde un navegador nuevo y avisa por email.
 * <p>
 * Cada navegador guarda un identificador aleatorio propio (localStorage) y lo manda al entrar;
 * aquí solo se guarda su hash. Un atacante con la contraseña no tiene ese identificador, así que
 * su entrada dispara el aviso. Si el navegador no lo manda, se usa su User-Agent (peor, pero algo).
 */
@Service
public class Dispositivos {

    public record EntradaNueva(String email, String nombre, Instant momento, String navegador, String ip) { }

    private final DispositivoConocidoRepository conocidos;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;

    public Dispositivos(DispositivoConocidoRepository conocidos, ApplicationEventPublisher eventos, Clock reloj) {
        this.conocidos = conocidos;
        this.eventos = eventos;
        this.reloj = reloj;
    }

    /** Devuelve true si es un navegador nuevo (y entonces se envía el aviso). */
    @Transactional
    public boolean comprobar(AuthService.Acceso acceso, String dispositivo, String userAgent, String ip) {
        Instant ahora = Instant.now(reloj);
        String id = dispositivo != null && !dispositivo.isBlank() ? dispositivo.strip() : "ua:" + (userAgent == null ? "" : userAgent);
        String hash = TokenInvitacion.hash(id);
        var existente = conocidos.findByAdminIdAndHash(acceso.adminId(), hash);
        if (existente.isPresent()) {
            existente.get().usado(ahora);
            return false;
        }
        String navegador = describir(userAgent);
        conocidos.save(new DispositivoConocido(acceso.adminId(), hash, navegador, ahora));
        eventos.publishEvent(new EntradaNueva(acceso.email(), acceso.nombre(), ahora, navegador, ip));
        return true;
    }

    /** "Chrome en Windows", "Safari en iPhone"… a partir del User-Agent. */
    static String describir(String ua) {
        if (ua == null || ua.isBlank()) return "Navegador desconocido";
        String navegador = ua.contains("Edg/") ? "Edge" : ua.contains("OPR/") ? "Opera" : ua.contains("Firefox/") ? "Firefox"
                : ua.contains("Chrome/") || ua.contains("CriOS/") ? "Chrome" : ua.contains("Safari/") ? "Safari" : "Navegador";
        String sistema = ua.contains("iPhone") ? "iPhone" : ua.contains("iPad") ? "iPad" : ua.contains("Android") ? "Android"
                : ua.contains("Windows") ? "Windows" : ua.contains("Mac OS X") ? "Mac" : ua.contains("Linux") ? "Linux" : "sistema desconocido";
        return navegador + " en " + sistema;
    }
}
