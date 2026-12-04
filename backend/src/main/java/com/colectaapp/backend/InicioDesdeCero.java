package com.colectaapp.backend;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivo;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Modo "desde cero" (perfil desde-cero): la app arranca sin datos de demostración,
 * como la encontraría un grado nuevo. Solo deja lo mínimo para empezar:
 * - el ciclo lectivo del año, activo;
 * - una organizadora para entrar e invitar a las familias.
 *
 * Usar una base de datos propia (SPRING_MONGODB_DATABASE) para no mezclar con la demo.
 * Variables opcionales: CICLO_ANIO (por defecto, el año actual), ORGANIZADORA_EMAIL
 * y ORGANIZADORA_PASSWORD.
 */
@Component
@Profile("desde-cero")
public class InicioDesdeCero implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InicioDesdeCero.class);

    private final ParticipanteRepository participanteRepository;
    private final CicloLectivoRepository cicloRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final int anio;

    public InicioDesdeCero(
            ParticipanteRepository participanteRepository,
            CicloLectivoRepository cicloRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ORGANIZADORA_EMAIL:organizadora@colectaapp.com}") String email,
            @Value("${ORGANIZADORA_PASSWORD:Organizadora123!}") String password,
            @Value("${CICLO_ANIO:0}") int anio) {
        this.participanteRepository = participanteRepository;
        this.cicloRepository = cicloRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.anio = anio > 0 ? anio : LocalDate.now().getYear();
    }

    @Override
    public void run(String... args) {
        if (cicloRepository.findAll().stream().noneMatch(CicloLectivo::isActivo)) {
            cicloRepository.findByAnio(anio)
                    .orElseGet(() -> cicloRepository.save(new CicloLectivo(null, anio, true)));
            log.info("Desde cero: ciclo lectivo {} creado.", anio);
        }

        boolean hayOrganizadora = participanteRepository.findAll().stream()
                .anyMatch(p -> p.getRol() == Rol.ADMINISTRADOR);
        if (hayOrganizadora) {
            return;
        }

        Participante organizadora = new Participante();
        organizadora.setNombre("Organizadora");
        organizadora.setApellido("del grado");
        organizadora.setEmail(email);
        organizadora.setPassword(passwordEncoder.encode(password));
        organizadora.setRol(Rol.ADMINISTRADOR);
        organizadora.setActivo(true);
        participanteRepository.save(organizadora);

        log.info("Desde cero: organizadora creada ({}). Cambiá la contraseña si no es una prueba.", email);
    }
}
