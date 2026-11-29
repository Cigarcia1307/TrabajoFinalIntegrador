package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.colectas.CicloLectivoRepository;
import com.colectaapp.backend.indices.dto.IndicesDtos.VotacionGrupoResponse;
import com.colectaapp.backend.indices.votacion.VotacionGrupoService;
import com.colectaapp.backend.indices.votacion.VotacionIndice;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class IngresoGrupoService {

    private final InvitacionGrupoService invitacionService;
    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;
    private final GrupoService grupoService;
    private final CicloLectivoRepository cicloRepository;
    private final VotacionGrupoService votacionService;

    public IngresoGrupoService(
            InvitacionGrupoService invitacionService,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository,
            GrupoService grupoService,
            CicloLectivoRepository cicloRepository,
            VotacionGrupoService votacionService) {

        this.invitacionService = invitacionService;
        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
        this.grupoService = grupoService;
        this.cicloRepository = cicloRepository;
        this.votacionService = votacionService;
    }

    @Transactional
    public IngresoGrupoResponse ingresarAlGrupo(
            String codigo,
            String participanteId,
            List<String> hijosIds,
            boolean aceptaCondiciones,
            String indiceVotado,
            String votacionId,
            String indiceAceptado,
            Double cantidadAceptada) {

        // 1. Verificar la cuenta del participante.
        if (participanteId == null || participanteId.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El participante es obligatorio.");
        }

        participanteRepository.findById(participanteId)
                .filter(Participante::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El participante no existe o está inactivo."));

        // 2. Validar el código de invitación.
        InvitacionGrupo invitacion =
                invitacionService.validarCodigo(codigo);

        String grupoId = invitacion.getGrupoId();

        // 3. Verificar que el grupo esté activo.
        Grupo grupo = grupoRepository.findById(grupoId)
                .filter(Grupo::isActivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El grupo no existe o está inactivo."));

        // 4. Evitar membresías duplicadas.
        var membresiaExistente = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId, participanteId);

        if (membresiaExistente.isPresent()) {

            if (membresiaExistente.get().isActivo()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ya pertenecés a este grupo.");
            }

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Tu membresía está inactiva. "
                            + "Contactá al administrador del grupo.");
        }

        // 5. Obtener el ciclo lectivo activo.
        var ciclo = cicloRepository
                .findByGrupoIdAndActivoTrue(grupoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El grupo no tiene un ciclo lectivo activo."));

        // 6. Crear la membresía.
        MembresiaGrupo membresia = new MembresiaGrupo();

        membresia.setGrupoId(grupoId);
        membresia.setParticipanteId(participanteId);
        membresia.setRol(Rol.PARTICIPANTE);
        membresia.setActivo(true);

        try {

            membresiaRepository.save(membresia);

        } catch (DuplicateKeyException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una membresía para este grupo.");
        }

        // 7. Validar y asociar los hijos seleccionados.
        membresia = grupoService.asociarHijosAlGrupo(
                grupoId,
                participanteId,
                hijosIds);

        // 8. Consultar el estado actualizado de la votación.
        VotacionGrupoResponse votacion =
                votacionService.consultar(
                        grupoId,
                        ciclo.getId(),
                        participanteId);

        // Verificar que la votación sea la que consultó el usuario.
        if (votacionId == null
                || !votacionId.equals(votacion.id())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La votación cambió. Consultá nuevamente "
                            + "las condiciones del grupo.");
        }

        // 9. Aplicar las reglas según el estado de la votación.
        switch (votacion.estado()) {

            case VotacionIndice.ABIERTA -> {

                if (indiceVotado == null
                        || indiceVotado.isBlank()) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Debés seleccionar un índice para ingresar.");
                }

                // Registrar el voto obligatorio.
                votacion = votacionService.votar(
                        grupoId,
                        ciclo.getId(),
                        participanteId,
                        indiceVotado);
            }

            case VotacionIndice.CERRADA -> {

                if (!aceptaCondiciones) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Debés aceptar las condiciones vigentes.");
                }

                // Verificar que acepta las condiciones actuales.
                if (!Objects.equals(
                        indiceAceptado,
                        votacion.indiceElegido())
                        || !Objects.equals(
                        cantidadAceptada,
                        votacion.cantidadUnidades())) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Las condiciones cambiaron. "
                                    + "Consultalas nuevamente.");
                }
            }

            case VotacionIndice.PENDIENTE_DESEMPATE -> {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La votación está pendiente de desempate. "
                                + "Esperá la resolución del administrador.");
            }

            default -> {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La votación no permite nuevos ingresos.");
            }
        }

        // 10. Devolver los datos sin exponer el rol.
        return new IngresoGrupoResponse(
                grupo,
                ciclo.getId(),
                membresia.getHijosIds(),
                votacion,
                false);
    }

    public record IngresoGrupoResponse(
            Grupo grupo,
            String cicloLectivoId,
            List<String> hijosIds,
            VotacionGrupoResponse votacion,
            boolean requiereVotar) {
    }
}