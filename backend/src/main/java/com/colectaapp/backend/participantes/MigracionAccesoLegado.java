package com.colectaapp.backend.participantes;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("migrar-acceso-legado")
public class MigracionAccesoLegado implements CommandLineRunner {

    private final MongoTemplate mongoTemplate;

    public MigracionAccesoLegado(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(String... args) {

        String base = mongoTemplate.getDb().getName();

        if (!"gestion_cumpleanos_multigrupos_test".equals(base)) {
            throw new IllegalStateException(
                    "La migración solo está habilitada en la base de pruebas");
        }

        List<String> emailsAutorizados = List.of(
                "juan.perez@gmail.com",
                "maria.gomez@gmail.com",
                "carlos.fernandez@gmail.com",
                "laura.paz@gmail.com",
                "diego.rios@gmail.com",
                "ana.suarez@gmail.com"
        );

        var resultado = mongoTemplate.getCollection("padres")
                .updateMany(
                        Filters.and(
                                Filters.in("email", emailsAutorizados),
                                Filters.eq("activo", true),
                                Filters.ne("accesoLegado", true)
                        ),
                        Updates.set("accesoLegado", true)
                );

        System.out.println(
                "Migración finalizada. Cuentas actualizadas: "
                        + resultado.getModifiedCount());
    }
}