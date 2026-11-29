package com.colectaapp.backend.colectas;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ColectaRepository extends MongoRepository<Colecta, String> {

    List<Colecta> findByCicloLectivo(int cicloLectivo);

    boolean existsByCicloLectivo(int cicloLectivo);

    List<Colecta> findByGrupoId(String grupoId);

    List<Colecta> findByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    boolean existsByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    Optional<Colecta> findByGrupoIdAndCicloLectivoIdAndBeneficiarioId(
            String grupoId, String cicloLectivoId, String beneficiarioId);
}