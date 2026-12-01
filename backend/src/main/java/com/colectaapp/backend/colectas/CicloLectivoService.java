package com.colectaapp.backend.colectas;

import com.colectaapp.backend.auth.Rol;
import com.colectaapp.backend.grupos.GrupoRepository;
import com.colectaapp.backend.grupos.MembresiaGrupoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class CicloLectivoService {

    private final CicloLectivoRepository cicloRepository;
    private final GrupoRepository grupoRepository;
    private final MembresiaGrupoRepository membresiaRepository;

    public CicloLectivoService(
            CicloLectivoRepository cicloRepository,
            GrupoRepository grupoRepository,
            MembresiaGrupoRepository membresiaRepository) {

        this.cicloRepository = cicloRepository;
        this.grupoRepository = grupoRepository;
        this.membresiaRepository = membresiaRepository;
    }

    @Transactional
    public CicloLectivo crearCiclo(
            String grupoId,
            String participanteId,
            LocalDate fechaInicio) {

        validarMembresia(grupoId, participanteId, true);

        if (fechaInicio == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha de inicio es obligatoria."
            );
        }

        if (cicloRepository.existsByGrupoIdAndActivoTrue(grupoId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El grupo ya tiene un ciclo activo."
            );
        }

        LocalDate fechaFin = fechaInicio.plusYears(1).minusDays(1);

        boolean superpuesto = cicloRepository.findByGrupoId(grupoId)
                .stream()
                .anyMatch(ciclo ->
                        ciclo.getFechaInicio() != null
                                && ciclo.getFechaFin() != null
                                && !fechaInicio.isAfter(ciclo.getFechaFin())
                                && !fechaFin.isBefore(ciclo.getFechaInicio())
                );

        if (superpuesto) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Las fechas se superponen con otro ciclo."
            );
        }

        CicloLectivo ciclo = new CicloLectivo();

        ciclo.setGrupoId(grupoId);
        ciclo.setFechaInicio(fechaInicio);
        ciclo.setFechaFin(fechaFin);
        ciclo.setAnio(fechaInicio.getYear());
        ciclo.setActivo(true);

        return cicloRepository.save(ciclo);
    }

    public List<CicloLectivo> listarCiclos(
            String grupoId,
            String participanteId) {

        validarMembresia(grupoId, participanteId, false);

        return cicloRepository.findByGrupoId(grupoId);
    }

    public CicloLectivo obtenerCicloActivo(
            String grupoId,
            String participanteId) {

        validarMembresia(grupoId, participanteId, false);

        return cicloRepository
                .findByGrupoIdAndActivoTrue(grupoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El grupo no tiene un ciclo activo."
                ));
    }

    private void validarMembresia(
            String grupoId,
            String participanteId,
            boolean requiereAdministrador) {

        var grupo = grupoRepository.findById(grupoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El grupo no existe."
                ));

        if (!grupo.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El grupo está inactivo."
            );
        }

        var membresia = membresiaRepository
                .findByGrupoIdAndParticipanteId(
                        grupoId, participanteId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No pertenece al grupo."
                ));

        if (requiereAdministrador
                && (!membresia.isActivo()
                || membresia.getRol() != Rol.ADMINISTRADOR)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tiene permisos para crear el ciclo."
            );
        }
    }
}