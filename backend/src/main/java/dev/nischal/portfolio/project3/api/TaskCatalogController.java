package dev.nischal.portfolio.project3.api;

import dev.nischal.portfolio.project3.dto.response.CatalogView;
import dev.nischal.portfolio.project3.service.catalog.TaskCatalogViewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The BA task catalog (the dropdown) and what the AI side can do on this server. */
@RestController
@RequestMapping("/api/p3/catalog")
public class TaskCatalogController {

    private final TaskCatalogViewService catalog;

    public TaskCatalogController(TaskCatalogViewService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public CatalogView catalog() {
        return catalog.view();
    }
}
