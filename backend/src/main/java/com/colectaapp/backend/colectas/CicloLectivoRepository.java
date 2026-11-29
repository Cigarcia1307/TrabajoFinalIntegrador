package com.colectaapp.backend.colectas;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CicloLectivoRepository extends MongoRepository<CicloLectivo, String> {

    Optional<CicloLectivo> findByAnio(int anio);

    Optional<CicloLectivo> findByGrupoIdAndActivoTrue(String grupoId);

    List<CicloLectivo> findByGrupoId(String grupoId);

    boolean existsByGrupoIdAndActivoTrue(String grupoId);
}