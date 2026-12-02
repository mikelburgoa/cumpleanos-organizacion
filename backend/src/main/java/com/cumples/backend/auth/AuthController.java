package com.cumples.backend.auth;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cumples.backend.comun.PeticionInvalidaException;
import com.cumples.backend.seguridad.RegistroSeguridad;
import com.cumples.backend.seguridad.TipoEvento;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Acceso al panel sin sesión: login, petición del enlace de recuperación y restablecimiento.
 * Cada intento queda en la actividad del panel y, si falla, en el registro de seguridad.
 * Al entrar desde un navegador nuevo se avisa por email (ver {@link Dispositivos}).
 * Las tres rutas tienen límite por IP (ver {@link com.cumples.backend.comun.FiltroLimiteSolicitudes}).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final RecuperacionService recuperacion;
    private final Dispositivos dispositivos;
    private final com.cumples.backend.auditoria.RegistroActividad registro;
    private final com.cumples.backend.comun.IpCliente ipCliente;
    private final RegistroSeguridad seguridad;

    public AuthController(AuthService auth, RecuperacionService recuperacion, Dispositivos dispositivos,
                          com.cumples.backend.auditoria.RegistroActividad registro, com.cumples.backend.comun.IpCliente ipCliente,
                          RegistroSeguridad seguridad) {
        this.auth = auth;
        this.recuperacion = recuperacion;
        this.dispositivos = dispositivos;
        this.registro = registro;
        this.ipCliente = ipCliente;
        this.seguridad = seguridad;
    }

    @PostMapping("/login")
    public AuthService.Sesion login(@Valid @RequestBody Credenciales c, jakarta.servlet.http.HttpServletRequest req) {
        AuthService.Acceso acceso;
        try {
            acceso = auth.login(c.email(), c.password(), c.dispositivo());
        } catch (CredencialesInvalidasException e) {
            registro.registrar((Long) null, "ACCESO_FALLIDO", null); // no guardamos el email probado
            seguridad.evento(TipoEvento.LOGIN_FALLIDO, e.getMotivo());
            throw e;
        }
        registro.registrar(acceso.adminId(), "ACCESO", null);
        String userAgent = req.getHeader("User-Agent");
        if (dispositivos.comprobar(acceso, c.dispositivo(), userAgent, ipCliente.de(req))) {
            registro.registrar(acceso.adminId(), "DISPOSITIVO_NUEVO", Dispositivos.describir(userAgent));
        }
        return acceso.sesion();
    }

    /** Siempre la misma respuesta, exista o no el email. */
    @PostMapping("/recuperar")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.ACCEPTED)
    public java.util.Map<String, String> recuperar(@Valid @RequestBody Recuperar r) {
        recuperacion.solicitar(r.email());
        registro.registrar((Long) null, "RECUPERACION_PEDIDA", null);
        return java.util.Map.of("estado", "enviado_si_existe");
    }

    @PostMapping("/restablecer")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void restablecer(@Valid @RequestBody Restablecer r) {
        Long adminId;
        try {
            adminId = recuperacion.restablecer(r.token(), r.nueva());
        } catch (PeticionInvalidaException e) {
            if ("enlace_invalido".equals(e.getMessage()) || "enlace_caducado".equals(e.getMessage())) {
                seguridad.evento(TipoEvento.ENLACE_RECUPERACION_INVALIDO, e.getMessage());
            }
            throw e;
        }
        registro.registrar(adminId, "PASSWORD_RESTABLECIDA", null);
    }

    public record Recuperar(@NotBlank @Size(max = 254) String email) { }

    public record Restablecer(@NotBlank @Size(max = 100) String token, @NotBlank @Size(max = 200) String nueva) { }

    /** Límites de longitud: BCrypt solo admite 72 bytes y así nadie manda textos enormes. */
    /** dispositivo: identificador aleatorio del navegador (opcional), para avisar de entradas desde uno nuevo. */
    public record Credenciales(@NotBlank @Size(max = 254) String email,
                               @NotBlank @Size(max = 72) String password,
                               @Size(max = 100) String dispositivo) { }
}
