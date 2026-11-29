package com.colectaapp.backend.grupos;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface GrupoRepository extends MongoRepository<Grupo, String> {

    boolean existsByNombreIgnoreCaseAndActivoTrue(String nombre);
}