package com.colectaapp.backend.colectas;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CicloLectivoRepository
        extends MongoRepository<CicloLectivo, String> {

    @Query("{ 'anio': ?0, 'grupoId': null }")
    Optional<CicloLectivo> findByAnio(int anio);

    @Query("{ 'grupoId': null }")
    List<CicloLectivo> findAllLegados();

    Optional<CicloLectivo> findByGrupoIdAndActivoTrue(
            String grupoId);

    List<CicloLectivo> findByGrupoId(String grupoId);

    boolean existsByGrupoIdAndActivoTrue(String grupoId);
}