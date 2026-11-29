package com.colectaapp.backend;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.core.env.Environment;

@Configuration
public class MongoTransactionConfig {

    @Bean
    public MongoTransactionManager mongoTransactionManager(
            MongoDatabaseFactory databaseFactory,
            Environment environment) {

        String nombreBase = databaseFactory.getMongoDatabase().getName();

        System.out.println("Base MongoDB efectiva: " + nombreBase);

        if (environment.matchesProfiles("verificar-mongo", "multigrupos-test")
                && !"gestion_cumpleanos_multigrupos_test".equals(nombreBase)) {

            throw new IllegalStateException(
                    "La base de datos no es la de pruebas.");
        }

        return new MongoTransactionManager(databaseFactory);
    }
}