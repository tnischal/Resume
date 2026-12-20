package dev.nischal.portfolio.project3.service.catalog;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;

import java.util.List;

/** Every BA task the agent can do, grouped by phase in catalog order. */
public interface TaskCatalog {

    List<TaskDefinition> all();

    /** @throws dev.nischal.portfolio.common.exception.NotFoundException unknown key */
    TaskDefinition require(String key);
}
