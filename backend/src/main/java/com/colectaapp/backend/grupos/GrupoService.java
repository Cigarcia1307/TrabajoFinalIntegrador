package com.colectaapp.backend.grupos;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.participantes.Beneficiario;
import com.colectaapp.backend.participantes.Participante;
import com.colectaapp.backend.participantes.ParticipanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    @Transactional
    public MembresiaGrupo asociarHijosAlGrupo(
            String grupoId,
            String participanteId,
            List<String> hijosIds) {

        if (grupoId == null || grupoId.isBlank()) {
            throw new IllegalArgumentException(
                    "El grupo es obligatorio.");
        }

        if (participanteId == null || participanteId.isBlank()) {
            throw new IllegalArgumentException(
                    "El participante es obligatorio.");
        }

        if (hijosIds == null || hijosIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe seleccionar al menos un hijo.");
        }

        Grupo grupo = grupoRepository.findById(grupoId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El grupo no existe."));

        if (!grupo.isActivo()) {
            throw new IllegalArgumentException(
                    "El grupo está inactivo.");
        }

        Participante participante = participanteRepository
                .findById(participanteId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El participante no existe."));

        if (!participante.isActivo()) {
            throw new IllegalArgumentException(
                    "El participante está inactivo.");
        }

        MembresiaGrupo membresia = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId, participanteId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El participante no pertenece al grupo."));

        if (!membresia.isActivo()) {
            throw new IllegalArgumentException(
                    "La membresía está inactiva.");
        }

        Set<String> idsUnicos = new HashSet<>();

        for (String hijoId : hijosIds) {

            if (hijoId == null || hijoId.isBlank()) {
                throw new IllegalArgumentException(
                        "El identificador del hijo no es válido.");
            }

            if (!idsUnicos.add(hijoId)) {
                throw new IllegalArgumentException(
                        "No se permiten hijos duplicados.");
            }
        }

        List<Beneficiario> hijos = participante.getHijos();

        if (hijos == null || hijos.isEmpty()) {
            throw new IllegalArgumentException(
                    "El participante no tiene hijos registrados.");
        }

        for (String hijoId : hijosIds) {

            boolean pertenece = hijos.stream()
                    .anyMatch(hijo -> hijoId.equals(hijo.getId()));

            if (!pertenece) {
                throw new IllegalArgumentException(
                        "El hijo seleccionado no pertenece al participante.");
            }
        }

        membresia.setHijosIds(new ArrayList<>(hijosIds));

        return membresiaRepository.save(membresia);
    }
}