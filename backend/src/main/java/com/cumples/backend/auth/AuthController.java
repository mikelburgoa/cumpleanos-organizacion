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

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    public AuthService.Sesion login(@Valid @RequestBody Credenciales c) {
        return auth.login(c.email(), c.password());
    }

    /** Límites de longitud: BCrypt solo admite 72 bytes y así nadie manda textos enormes. */
    public record Credenciales(@NotBlank @Size(max = 254) String email,
                               @NotBlank @Size(max = 72) String password) { }
}
