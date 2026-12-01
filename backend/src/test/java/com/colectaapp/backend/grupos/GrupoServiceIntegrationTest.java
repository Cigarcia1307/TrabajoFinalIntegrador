package com.colectaapp.backend.grupos;

import com.colectaapp.backend.participantes.ParticipanteRepository;
import com.colectaapp.backend.participantes.Participante;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.mongodb.database=gestion_cumpleanos_multigrupos_test",
        "spring.data.mongodb.auto-index-creation=false"
})
@ActiveProfiles("verificar-mongo")
class GrupoServiceIntegrationTest {

    @Autowired
    private GrupoService grupoService;

    @Autowired
    private GrupoRepository grupoRepository;

    @Autowired
    private ParticipanteRepository participanteRepository;

    @MockitoSpyBean
    private MembresiaGrupoRepository membresiaRepository;

    private String participanteId;

    @AfterEach
    void eliminarParticipanteDePrueba() {
        if (participanteId != null) {
            participanteRepository.deleteById(participanteId);
        }
    }

    @Test
    void debeRevertirGrupoSiFallaMembresia() {

        Participante participante = new Participante();
        participante.setNombre("Participante");
        participante.setApellido("De prueba");
        participante.setEmail("rollback-" + UUID.randomUUID() + "@example.org");
        participanteId = participanteRepository.save(participante).getId();

        String nombreGrupo = "Rollback-Test-" + UUID.randomUUID();

        doThrow(new IllegalStateException("Fallo simulado"))
                .when(membresiaRepository)
                .save(any(MembresiaGrupo.class));

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                () -> grupoService.crearGrupo(
                        nombreGrupo, participanteId));

        assertEquals("Fallo simulado", excepcion.getMessage());

        assertFalse(
                grupoRepository
                        .existsByNombreIgnoreCaseAndActivoTrue(nombreGrupo),
                "El grupo no debería quedar guardado"
        );
    }
}