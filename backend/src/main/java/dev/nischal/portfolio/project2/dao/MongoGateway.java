package dev.nischal.portfolio.project2.dao;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.project2.config.MongoSettings;
import jakarta.annotation.PreDestroy;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Owns the MongoDB connection. The database is optional: without {@code MONGODB_URI} the rest of the site still
 * runs, and only Project 2 answers "not connected".
 */
@Component
public class MongoGateway {

    private static final int TIMEOUT_SECONDS = 10;

    private final MongoClient client;
    private final MongoTemplate template;

    public MongoGateway(MongoSettings settings) {
        this.client = settings.configured() ? MongoClients.create(clientSettings(settings.uri())) : null;
        this.template = client == null ? null : new MongoTemplate(client, settings.database());
    }

    private static MongoClientSettings clientSettings(String uri) {
        return MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applicationName("portfolio-project2")
                .applyToClusterSettings(c -> c.serverSelectionTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                .build();
    }

    public boolean configured() {
        return template != null;
    }

    MongoClient client() {
        template();   // same "not connected" error
        return client;
    }

    MongoTemplate template() {
        if (template == null) {
            throw new ServiceUnavailableException("The scripture database is not connected: set MONGODB_URI on the server.");
        }
        return template;
    }

    @PreDestroy
    void close() {
        if (client != null) client.close();
    }
}
