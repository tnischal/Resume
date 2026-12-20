package dev.nischal.portfolio.project3.api;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.DocRequest;
import dev.nischal.portfolio.project3.dto.response.KnowledgeDocDto;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Company documents: policies, guardrails, templates, standards, glossaries. */
@RestController
@RequestMapping("/api/p3/docs")
public class KnowledgeController {

    private final KnowledgeService knowledge;

    public KnowledgeController(KnowledgeService knowledge) {
        this.knowledge = knowledge;
    }

    @GetMapping
    public List<KnowledgeDocDto> list(WorkspaceId ws) {
        return knowledge.list(ws);
    }

    @PostMapping
    public KnowledgeDocDto add(WorkspaceId ws, @Valid @RequestBody DocRequest request) {
        return knowledge.add(ws, request);
    }

    @GetMapping("/{id}")
    public Map<String, String> content(WorkspaceId ws, @PathVariable Long id) {
        return Map.of("content", knowledge.content(ws, id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(WorkspaceId ws, @PathVariable Long id) {
        knowledge.delete(ws, id);
        return ResponseEntity.noContent().build();
    }
}
