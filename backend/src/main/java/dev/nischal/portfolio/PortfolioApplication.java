package dev.nischal.portfolio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * One Spring Boot app hosting the resume site and every AI project.
 * Each project lives in its own package (a "modular monolith"): in production
 * each module could be split out into its own microservice.
 */
@SpringBootApplication
@EnableScheduling
public class PortfolioApplication {
    public static void main(String[] args) {
        SpringApplication.run(PortfolioApplication.class, args);
    }
}
