package com.colectaapp.backend.indices.votacion;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface VotacionIndiceRepository
        extends MongoRepository<VotacionIndice, String> {

    // Consultar exclusivamente las votaciones del sistema anterior.
    @Query("{ 'ciclo_lectivo': ?0, 'grupo_id': null }")
    Optional<VotacionIndice> findByCicloLectivo(int cicloLectivo);

    // Consultar las votaciones del nuevo sistema multigrupo.
    Optional<VotacionIndice> findByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    boolean existsByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    @Query("{ 'estado': ?0, 'fecha_vencimiento': { '$lte': ?1 }, 'grupo_id': { '$type': 'string' } }")
    List<VotacionIndice> findByEstadoAndFechaVencimientoLessThanEqual(
            String estado, Instant fechaVencimiento);
}