
package com.colectaapp.backend;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

        @Bean
        public JwtAuthenticationConverter jwtAuthenticationConverter() {
                JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();

                authoritiesConverter.setAuthoritiesClaimName("rol");
                authoritiesConverter.setAuthorityPrefix("ROLE_");

                JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

                converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

                return converter;
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();

                // Puertos utilizados por React durante el desarrollo.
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

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

                source.registerCorsConfiguration("/**", config);

                return source;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http,
                        JwtAuthenticationConverter jwtAuthenticationConverter)
                        throws Exception {

                http
                                // Habilitar CORS para el frontend React.
                                .cors(cors -> {
                                })
                                .csrf(csrf -> csrf.disable())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/api/auth/login")
                                                .permitAll()
                                                .requestMatchers("/api/auth/registro")
                                                .permitAll()
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/auth/me")
                                                .authenticated()
                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/auth/invitaciones")
                                                .hasRole("ADMINISTRADOR")
                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/participantes")
                                                .hasRole("ADMINISTRADOR")
                                                .requestMatchers(
                                                                HttpMethod.PATCH,
                                                                "/api/participantes/*/baja")
                                                .hasRole("ADMINISTRADOR")
                                                .requestMatchers("/api/participantes/**")
                                                .hasAnyRole("ADMINISTRADOR", "PARTICIPANTE")
                                                // La rueda del año: verla en detalle y armarla es de la organizadora.
                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/ciclos/*")
                                                .hasRole("ADMINISTRADOR")
                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/ciclos/*/rueda")
                                                .hasRole("ADMINISTRADOR")
                                                .requestMatchers(
                                                                HttpMethod.PUT,
                                                                "/api/ciclos/*/rueda/voluntario")
                                                .hasRole("ADMINISTRADOR")
                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/voluntarios/*")
                                                .hasRole("PARTICIPANTE")
                                                .anyRequest().authenticated())
                                .oauth2ResourceServer(oauth2 -> oauth2
                                                .jwt(jwt -> jwt
                                                                .jwtAuthenticationConverter(
                                                                                jwtAuthenticationConverter)));

                return http.build();
        }
}
