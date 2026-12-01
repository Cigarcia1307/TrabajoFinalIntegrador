package com.colectaapp.backend.colectas;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ColectaRepository
        extends MongoRepository<Colecta, String> {

    @Query("{ 'ciclo_lectivo': ?0, 'grupo_id': null }")
    List<Colecta> findByCicloLectivo(int cicloLectivo);

    @Query(value = "{ 'ciclo_lectivo': ?0, 'grupo_id': null }",
            exists = true)
    boolean existsByCicloLectivo(int cicloLectivo);

    @Query("{ 'grupo_id': null }")
    List<Colecta> findAllLegadas();

    List<Colecta> findByGrupoId(String grupoId);

    List<Colecta> findByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    boolean existsByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    Optional<Colecta> findByGrupoIdAndCicloLectivoIdAndBeneficiarioId(
            String grupoId, String cicloLectivoId, String beneficiarioId);

    @Query("{ '_id': ?0, 'grupo_id': null }")
    Optional<Colecta> findLegadaById(String id);
}