package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import org.springframework.stereotype.Service;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class GrupoService {

    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;
    private final ParticipanteRepository participanteRepository;

    public GrupoService(
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository,
            ParticipanteRepository participanteRepository) {

        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
        this.participanteRepository = participanteRepository;
    }

    @Transactional
    public Grupo crearGrupo(String nombre, String participanteId) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del grupo es obligatorio.");
        }

        if (participanteId == null || participanteId.isBlank()) {
            throw new IllegalArgumentException(
                    "El participante es obligatorio.");
        }
        Participante participante = participanteRepository
                .findById(participanteId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El participante no existe."));

        if (!participante.isActivo()) {
            throw new IllegalArgumentException(
                    "El participante está inactivo.");
        }

        Grupo grupo = new Grupo();
        grupo.setNombre(nombre.trim());
        grupo.setCreadoPor(participanteId);

        grupo = grupoRepository.save(grupo);

        MembresiaGrupo membresia = new MembresiaGrupo();
        membresia.setGrupoId(grupo.getId());
        membresia.setParticipanteId(participanteId);
        membresia.setRol(Rol.ADMINISTRADOR);

        membresiaRepository.save(membresia);

        return grupo;
    }

    public boolean existeNombreGrupo(String nombre) {
        return grupoRepository
                .existsByNombreIgnoreCaseAndActivoTrue(nombre.trim());
    }

    public List<Grupo> obtenerMisGrupos(String participanteId) {

        List<MembresiaGrupo> membresias = membresiaRepository
                .findByParticipanteIdAndActivoTrue(participanteId);

        List<String> gruposIds = membresias.stream()
                .map(MembresiaGrupo::getGrupoId)
                .toList();

        return grupoRepository.findAllById(gruposIds)
                .stream()
                .filter(Grupo::isActivo)
                .toList();
    }
}