package com.colectaapp.backend.grupos;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MembresiaGrupoRepository
        extends MongoRepository<MembresiaGrupo, String> {

    List<MembresiaGrupo> findByParticipanteIdAndActivoTrue(
            String participanteId);

    List<MembresiaGrupo> findByGrupoIdAndActivoTrue(
            String grupoId);

    Optional<MembresiaGrupo> findByGrupoIdAndParticipanteId(
            String grupoId, String participanteId);

    boolean existsByGrupoIdAndParticipanteId(
            String grupoId, String participanteId);
}
