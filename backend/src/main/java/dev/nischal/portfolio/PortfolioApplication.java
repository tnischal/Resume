package dev.nischal.portfolio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * One Spring Boot app hosting the resume site and every AI project.
 * Each project lives in its own package ({@code resume}, {@code project1}, ...) with the same
 * layers inside (api, dto, service, dao, repo, entity), a "modular monolith": in production
 * each module could be split out into its own microservice. Shared code lives in {@code common}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class PortfolioApplication {
    public static void main(String[] args) {
        SpringApplication.run(PortfolioApplication.class, args);
    }
}
