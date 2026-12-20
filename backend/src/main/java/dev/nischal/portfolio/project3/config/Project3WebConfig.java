package dev.nischal.portfolio.project3.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class Project3WebConfig implements WebMvcConfigurer {

    private final WorkspaceIdResolver workspaceIdResolver;

    public Project3WebConfig(WorkspaceIdResolver workspaceIdResolver) {
        this.workspaceIdResolver = workspaceIdResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(workspaceIdResolver);
    }
}
