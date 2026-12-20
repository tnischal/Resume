package dev.nischal.portfolio.project3.api;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.InitiativeRequest;
import dev.nischal.portfolio.project3.dto.request.InputRequest;
import dev.nischal.portfolio.project3.dto.response.*;
import dev.nischal.portfolio.project3.service.generation.GenerationService;
import dev.nischal.portfolio.project3.service.initiative.InitiativeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Initiatives, their evidence, the context a task would build on, and saved runs. */
@RestController
@RequestMapping("/api/p3")
public class InitiativeController {

    private final InitiativeService initiatives;
    private final GenerationService generation;

    public InitiativeController(InitiativeService initiatives, GenerationService generation) {
        this.initiatives = initiatives;
        this.generation = generation;
    }

    @GetMapping("/initiatives")
    public List<InitiativeDto> list(WorkspaceId ws) {
        return initiatives.list(ws);
    }

    @PostMapping("/initiatives")
    public InitiativeDto create(WorkspaceId ws, @Valid @RequestBody InitiativeRequest request) {
        return initiatives.create(ws, request);
    }

    @GetMapping("/initiatives/{id}")
    public InitiativeDetail detail(WorkspaceId ws, @PathVariable Long id) {
        return initiatives.detail(ws, id);
    }

    @DeleteMapping("/initiatives/{id}")
    public ResponseEntity<Void> delete(WorkspaceId ws, @PathVariable Long id) {
        initiatives.delete(ws, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/initiatives/{id}/context")
    public TaskContextView context(WorkspaceId ws, @PathVariable Long id, @RequestParam String task) {
        return initiatives.context(ws, id, task);
    }

    @PostMapping("/initiatives/{id}/inputs")
    public InputDto addInput(WorkspaceId ws, @PathVariable Long id, @Valid @RequestBody InputRequest request) {
        return initiatives.addInput(ws, id, request);
    }

    @DeleteMapping("/inputs/{id}")
    public ResponseEntity<Void> deleteInput(WorkspaceId ws, @PathVariable Long id) {
        initiatives.deleteInput(ws, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/runs/{id}")
    public RunView run(WorkspaceId ws, @PathVariable Long id) {
        return generation.run(ws, id);
    }
}
