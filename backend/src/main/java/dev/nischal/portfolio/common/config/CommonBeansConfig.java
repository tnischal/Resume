package dev.nischal.portfolio.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.random.RandomGenerator;

/** Shared infrastructure beans, injectable so tests can make randomness deterministic. */
@Configuration
public class CommonBeansConfig {
    @Bean
    public RandomGenerator randomGenerator() {
        return RandomGenerator.getDefault();
    }
}
