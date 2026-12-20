package dev.nischal.portfolio.project2.config;

import dev.nischal.portfolio.project2.api.guard.ApiGuardInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** The anti-scraping guard runs in front of the reader's API only; "Ask" has its own per-IP limit (app.rate-limit). */
@Configuration
public class Project2WebConfig implements WebMvcConfigurer {

    private final ApiGuardInterceptor apiGuardInterceptor;

    public Project2WebConfig(ApiGuardInterceptor apiGuardInterceptor) {
        this.apiGuardInterceptor = apiGuardInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(apiGuardInterceptor)
                .addPathPatterns("/api/p2/**")
                .excludePathPatterns("/api/p2/rag/**");
    }
}
