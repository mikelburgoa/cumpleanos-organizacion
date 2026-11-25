package com.cumples.backend.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** La cuenta de la administradora (requiere sesión: está bajo /api/admin). */
@RestController
@RequestMapping("/api/admin/cuenta")
public class CuentaController {

    private final AuthService auth;

    public CuentaController(AuthService auth) {
        this.auth = auth;
    }

    /** Devuelve una sesión nueva: las demás sesiones abiertas se cierran. */
    @PostMapping("/password")
    public AuthService.Sesion cambiarPassword(@Valid @RequestBody CambioPassword c, @AuthenticationPrincipal Jwt jwt) {
        return auth.cambiarPassword(Long.valueOf(jwt.getSubject()), c.actual(), c.nueva());
    }

    // Tope generoso de caracteres; los límites reales (12 caracteres, 72 bytes) los aplica ReglasPassword
    public record CambioPassword(@NotBlank @Size(max = 200) String actual,
                                 @NotBlank @Size(max = 200) String nueva) { }
}
