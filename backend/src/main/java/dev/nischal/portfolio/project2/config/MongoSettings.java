package dev.nischal.portfolio.project2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The scripture database ({@code app.p2.mongodb.*}).
 *
 * @param uri      connection string from the environment ({@code MONGODB_URI}); blank = Project 2 is offline
 * @param database database name
 */
@ConfigurationProperties(prefix = "app.p2.mongodb")
public record MongoSettings(String uri, String database) {

    public boolean configured() {
        return uri != null && !uri.isBlank();
    }
}
