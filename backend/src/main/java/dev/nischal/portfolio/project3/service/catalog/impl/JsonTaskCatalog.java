package dev.nischal.portfolio.project3.service.catalog.impl;

import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.service.catalog.TaskCatalog;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Loads the catalog from {@code project3/task-catalog.json} once, at startup, and checks it is well-formed. */
@Component
public class JsonTaskCatalog implements TaskCatalog {

    static final String RESOURCE = "project3/task-catalog.json";

    private record CatalogFile(List<TaskDefinition> tasks) {
    }

    private final Map<String, TaskDefinition> byKey = new LinkedHashMap<>();

    public JsonTaskCatalog(JsonMapper json) {
        try (InputStream in = new ClassPathResource(RESOURCE).getInputStream()) {
            for (TaskDefinition task : json.readValue(in, CatalogFile.class).tasks()) {
                validate(task);
                if (byKey.putIfAbsent(task.key(), task) != null) {
                    throw new IllegalStateException("Duplicate task key in catalog: " + task.key());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + RESOURCE, e);
        }
        byKey.values().forEach(t -> t.buildsOn().forEach(dep -> {
            if (!byKey.containsKey(dep)) throw new IllegalStateException(t.key() + " builds on unknown task " + dep);
        }));
    }

    private static void validate(TaskDefinition t) {
        if (t.key() == null || t.name() == null || t.sections().isEmpty()) {
            throw new IllegalStateException("Task needs a key, a name and sections: " + t.key());
        }
        if (t.hasRule("ids") && (t.idPrefix() == null || t.idPrefix().isBlank())) {
            throw new IllegalStateException("Task " + t.key() + " has the ids rule but no idPrefix");
        }
    }

    @Override
    public List<TaskDefinition> all() {
        return List.copyOf(byKey.values());
    }

    @Override
    public TaskDefinition require(String key) {
        TaskDefinition task = byKey.get(key);
        if (task == null) throw new NotFoundException("Task", key);
        return task;
    }
}
