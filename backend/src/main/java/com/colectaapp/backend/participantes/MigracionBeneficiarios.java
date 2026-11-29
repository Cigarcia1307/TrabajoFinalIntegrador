package com.colectaapp.backend.participantes;

import org.bson.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;

import java.util.List;
import java.util.UUID;

@Component
@Profile("migrar-beneficiarios")
public class MigracionBeneficiarios implements CommandLineRunner {

    private final MongoTemplate mongoTemplate;

    public MigracionBeneficiarios(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(String... args) {

        String base = mongoTemplate.getDb().getName();

        if (!"gestion_cumpleanos_multigrupos_test".equals(base)) {
            throw new IllegalStateException(
                    "La migración solo está habilitada en la base de pruebas");
        }

        int migrados = 0;

        var coleccion = mongoTemplate.getCollection("padres");

        for (Document padre : coleccion.find()) {

            List<Document> hijos =
                    padre.getList("hijos", Document.class);

            if (hijos == null) {
                continue;
            }

            for (int indice = 0; indice < hijos.size(); indice++) {

                Document hijo = hijos.get(indice);
                Object id = hijo.get("_id");

                if (id == null
                        || (id instanceof String texto && texto.isBlank())) {

                    String nuevoId = UUID.randomUUID().toString();

                    String campo = "hijos." + indice + "._id";

                    var resultado = coleccion.updateOne(
                            Filters.and(
                                    Filters.eq("_id", padre.get("_id")),
                                    Filters.eq("hijos", hijos)
                            ),
                            Updates.set(campo, nuevoId)
                    );

                    if (resultado.getModifiedCount() == 1) {
                        hijo.put("_id", nuevoId);
                        migrados++;
                    } else {
                        throw new IllegalStateException(
                                "El documento cambió durante la migración");
                    }
                }
            }
        }

        System.out.println(
                "Migración finalizada. Beneficiarios actualizados: "
                        + migrados);
    }
}
