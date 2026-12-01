package com.colectaapp.backend;

import java.util.ArrayList;
import java.util.List;

import com.colectaapp.backend.participantes.ParticipanteRepository;
import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

        @Bean
        public JwtAuthenticationConverter jwtAuthenticationConverter(
                ParticipanteRepository participanteRepository) {

                JwtAuthenticationConverter converter =
                        new JwtAuthenticationConverter();

                converter.setJwtGrantedAuthoritiesConverter(jwt -> {

                        List<GrantedAuthority> authorities = new ArrayList<>();

                        participanteRepository.findByEmail(jwt.getSubject())
                                .filter(p -> p.isActivo())
                                .ifPresent(p -> {

                                        authorities.add(
                                                new SimpleGrantedAuthority("CUENTA_ACTIVA"));

                                        authorities.add(
                                                new SimpleGrantedAuthority(
                                                        "ROLE_" + p.getRol().name()));

                                        if (p.isAccesoLegado()) {

                                                authorities.add(
                                                        new SimpleGrantedAuthority("ACCESO_LEGADO"));

                                                authorities.add(
                                                        new SimpleGrantedAuthority(
                                                                "LEGADO_" + p.getRol().name()));
                                        }
                                });

                        return authorities;
                });

                return converter;
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {

                CorsConfiguration config = new CorsConfiguration();

                config.setAllowedOrigins(List.of(
                        "http://localhost:5173",
                        "http://localhost:5174",
                        "http://localhost:5175",
                        "https://colectaapp-frontend.onrender.com"));

                config.setAllowedMethods(List.of(
                        "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

                config.setAllowedHeaders(List.of(
                        "Authorization", "Content-Type"));

                config.setAllowCredentials(false);

                UrlBasedCorsConfigurationSource source =
                        new UrlBasedCorsConfigurationSource();

                source.registerCorsConfiguration("/**", config);

                return source;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                HttpSecurity http,
                JwtAuthenticationConverter jwtAuthenticationConverter)
                throws Exception {

                http
                        .cors(cors -> {})
                        .csrf(csrf -> csrf.disable())

                        .sessionManagement(session -> session
                                .sessionCreationPolicy(
                                        SessionCreationPolicy.STATELESS))

                        .authorizeHttpRequests(auth -> auth

                                // Permitir el procesamiento interno de errores.
                                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                                // Endpoints públicos.
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/auth/login",
                                        "/api/auth/registro")
                                .permitAll()

                                // Cuenta autenticada y activa.
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/auth/me")
                                .hasAuthority("CUENTA_ACTIVA")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/indices",
                                        "/api/indices/*/cotizacion-actual")
                                .hasAuthority("CUENTA_ACTIVA")

                                // Nuevo sistema de multigrupos.
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/precios-referencia/grupos/**")
                                .hasAuthority("CUENTA_ACTIVA")

                                .requestMatchers(
                                        "/api/grupos/**",
                                        "/api/cuenta",
                                        "/api/cuenta/**")
                                .hasAuthority("CUENTA_ACTIVA")

                                // Invitaciones del sistema anterior.
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/auth/invitaciones")
                                .hasAuthority("LEGADO_ADMINISTRADOR")

                                // Administración anterior.
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/participantes")
                                .hasAuthority("LEGADO_ADMINISTRADOR")

                                .requestMatchers(
                                        HttpMethod.PATCH,
                                        "/api/participantes/*/baja")
                                .hasAuthority("LEGADO_ADMINISTRADOR")

                                // Participantes del sistema anterior.
                                .requestMatchers("/api/participantes/**")
                                .hasAuthority("ACCESO_LEGADO")

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/voluntarios/*")
                                .hasAuthority("LEGADO_PARTICIPANTE")

                                // Módulos pendientes de migración.
                                .requestMatchers(
                                        "/api/ciclos/**",
                                        "/api/colectas/**",
                                        "/api/voluntarios/**",
                                        "/api/precios-referencia/**",
                                        "/api/indices/**")
                                .hasAuthority("ACCESO_LEGADO")

                                // Bloquear rutas no autorizadas expresamente.
                                .anyRequest().denyAll())

                        .oauth2ResourceServer(oauth2 -> oauth2
                                .jwt(jwt -> jwt
                                        .jwtAuthenticationConverter(
                                                jwtAuthenticationConverter)));

                return http.build();
        }
}