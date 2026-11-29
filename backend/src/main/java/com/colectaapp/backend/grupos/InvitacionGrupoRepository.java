package com.colectaapp.backend.grupos;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface InvitacionGrupoRepository
        extends MongoRepository<InvitacionGrupo, String> {

    Optional<InvitacionGrupo> findByCodigoHash(String codigoHash);

    boolean existsByCodigoHash(String codigoHash);

    List<InvitacionGrupo> findByGrupoIdAndActivaTrue(String grupoId);

    List<InvitacionGrupo> findByGrupoId(String grupoId);
}