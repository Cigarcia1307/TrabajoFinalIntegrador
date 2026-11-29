package com.colectaapp.backend.indices.votacion;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface VotacionIndiceRepository
        extends MongoRepository<VotacionIndice, String> {

    Optional<VotacionIndice> findByCicloLectivo(int cicloLectivo);

    Optional<VotacionIndice> findByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    boolean existsByGrupoIdAndCicloLectivoId(
            String grupoId, String cicloLectivoId);

    List<VotacionIndice> findByEstadoAndFechaVencimientoLessThanEqual(
            String estado, Instant fechaVencimiento);
}