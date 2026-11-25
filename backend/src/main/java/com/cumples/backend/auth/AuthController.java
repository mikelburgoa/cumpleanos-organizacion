package com.cumples.backend.auth;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final RecuperacionService recuperacion;

    public AuthController(AuthService auth, RecuperacionService recuperacion) {
        this.auth = auth;
        this.recuperacion = recuperacion;
    }

    @PostMapping("/login")
    public AuthService.Sesion login(@Valid @RequestBody Credenciales c) {
        return auth.login(c.email(), c.password());
    }

    /** Siempre la misma respuesta, exista o no el email. */
    @PostMapping("/recuperar")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.ACCEPTED)
    public java.util.Map<String, String> recuperar(@Valid @RequestBody Recuperar r) {
        recuperacion.solicitar(r.email());
        return java.util.Map.of("estado", "enviado_si_existe");
    }

    @PostMapping("/restablecer")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void restablecer(@Valid @RequestBody Restablecer r) {
        recuperacion.restablecer(r.token(), r.nueva());
    }

    public record Recuperar(@NotBlank @Size(max = 254) String email) { }

    public record Restablecer(@NotBlank @Size(max = 100) String token, @NotBlank @Size(max = 200) String nueva) { }

    /** Límites de longitud: BCrypt solo admite 72 bytes y así nadie manda textos enormes. */
    public record Credenciales(@NotBlank @Size(max = 254) String email,
                               @NotBlank @Size(max = 72) String password) { }
}
