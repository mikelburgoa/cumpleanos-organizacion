package com.cumples.backend.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.cumples.backend.seguridad.EntradaDenegada;

@Configuration
public class SecurityConfig {

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, EntradaDenegada entradaDenegada) throws Exception {
        http
            .cors(Customizer.withDefaults())
            // API sin cookies: el token viaja en la cabecera Authorization, así que CSRF no aplica
            .csrf(csrf -> csrf.disable())
            // Cabeceras de seguridad. La API solo devuelve JSON: no necesita cargar nada ni
            // mostrarse dentro de otra web, así que la política es "nada de nada".
            .headers(h -> h
                .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                .frameOptions(f -> f.deny())
                .referrerPolicy(r -> r.policy(ReferrerPolicy.NO_REFERRER))
                // Detrás del proxy la conexión interna es HTTP, así que se fuerza HSTS siempre
                .httpStrictTransportSecurity(hsts -> hsts
                    .requestMatcher(AnyRequestMatcher.INSTANCE)
                    .maxAgeInSeconds(31_536_000)
                    .includeSubDomains(true))
                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy",
                    "camera=(), microphone=(), geolocation=(), payment=()"))
            )
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Público
                .requestMatchers("/api/health", "/api/ping", "/error").permitAll()
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/api/auth/login", "/api/auth/recuperar", "/api/auth/restablecer").permitAll()
                // Panel de la organizadora: token JWT obligatorio
                .requestMatchers("/api/admin/**").authenticated()
                // Todo lo demás, cerrado por defecto
                .anyRequest().denyAll()
            )
            // Valida el token JWT (firma, caducidad) en cada petición a /api/admin/**
            .oauth2ResourceServer(o -> {
                o.jwt(Customizer.withDefaults());
                // Cada rechazo (token falso o caducado) queda como evento de seguridad
                o.authenticationEntryPoint(entradaDenegada);
                o.accessDeniedHandler(entradaDenegada);
            })
            // Y también los accesos sin token a rutas cerradas (escáneres que prueban /wp-admin, /.env…)
            .exceptionHandling(e -> e
                .authenticationEntryPoint(entradaDenegada)
                .accessDeniedHandler(entradaDenegada));

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
