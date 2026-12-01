package com.colectaapp.backend.grupos;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface SolicitudGrupoRepository
        extends MongoRepository<SolicitudGrupo, String> {

    List<SolicitudGrupo> findByGrupoIdAndEstadoOrderByFechaSolicitudAsc(
            String grupoId, String estado);

    List<SolicitudGrupo> findByGrupoIdAndParticipanteIdOrderByFechaSolicitudDesc(
            String grupoId, String participanteId);

    boolean existsByGrupoIdAndParticipanteIdAndEstado(
            String grupoId, String participanteId, String estado);
}
