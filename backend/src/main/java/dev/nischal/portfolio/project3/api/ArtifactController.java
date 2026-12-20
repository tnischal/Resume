package dev.nischal.portfolio.project3.api;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.AnswersRequest;
import dev.nischal.portfolio.project3.dto.request.ArtifactEditRequest;
import dev.nischal.portfolio.project3.dto.response.ArtifactDto;
import dev.nischal.portfolio.project3.dto.response.ArtifactVersionDto;
import dev.nischal.portfolio.project3.service.artifact.ArtifactService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Generated artifacts: read, edit (new version), approve, version history, open questions. */
@RestController
@RequestMapping("/api/p3/artifacts/{id}")
public class ArtifactController {

    private final ArtifactService artifacts;

    public ArtifactController(ArtifactService artifacts) {
        this.artifacts = artifacts;
    }

    @GetMapping
    public ArtifactDto get(WorkspaceId ws, @PathVariable Long id) {
        return artifacts.get(ws, id);
    }

    @PutMapping
    public ArtifactDto edit(WorkspaceId ws, @PathVariable Long id, @Valid @RequestBody ArtifactEditRequest request) {
        return artifacts.edit(ws, id, request);
    }

    @PostMapping("/approve")
    public ArtifactDto approve(WorkspaceId ws, @PathVariable Long id) {
        return artifacts.approve(ws, id);
    }

    @GetMapping("/versions")
    public List<ArtifactVersionDto> versions(WorkspaceId ws, @PathVariable Long id) {
        return artifacts.versions(ws, id);
    }

    @PostMapping("/versions/{version}/restore")
    public ArtifactDto restore(WorkspaceId ws, @PathVariable Long id, @PathVariable int version) {
        return artifacts.restore(ws, id, version);
    }

    @PostMapping("/answers")
    public ArtifactDto answer(WorkspaceId ws, @PathVariable Long id, @RequestBody AnswersRequest request) {
        return artifacts.answerOpenQuestions(ws, id, request);
    }
}
