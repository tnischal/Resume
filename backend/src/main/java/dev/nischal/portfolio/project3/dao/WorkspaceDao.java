package dev.nischal.portfolio.project3.dao;

import dev.nischal.portfolio.project3.repo.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Whole-workspace operations: finding idle workspaces and deleting everything in one. */
@Repository
public class WorkspaceDao {

    private final BaProfileRepository profiles;
    private final KnowledgeDocRepository docs;
    private final KnowledgeChunkRepository chunks;
    private final InitiativeRepository initiatives;
    private final InputItemRepository inputs;
    private final ArtifactRepository artifacts;
    private final ArtifactVersionRepository versions;
    private final ClarificationRepository clarifications;
    private final GenerationRunRepository runs;

    public WorkspaceDao(BaProfileRepository profiles, KnowledgeDocRepository docs, KnowledgeChunkRepository chunks,
                        InitiativeRepository initiatives, InputItemRepository inputs, ArtifactRepository artifacts,
                        ArtifactVersionRepository versions, ClarificationRepository clarifications,
                        GenerationRunRepository runs) {
        this.profiles = profiles;
        this.docs = docs;
        this.chunks = chunks;
        this.initiatives = initiatives;
        this.inputs = inputs;
        this.artifacts = artifacts;
        this.versions = versions;
        this.clarifications = clarifications;
        this.runs = runs;
    }

    @Transactional(readOnly = true)
    public List<String> idleSince(Instant cutoff) {
        return profiles.findByLastActiveAtBefore(cutoff).stream().map(p -> p.getWorkspaceId()).toList();
    }

    @Transactional
    public void deleteAll(String workspaceId) {
        chunks.deleteByWorkspaceId(workspaceId);
        versions.deleteByWorkspaceId(workspaceId);
        clarifications.deleteByWorkspaceId(workspaceId);
        runs.deleteByWorkspaceId(workspaceId);
        artifacts.deleteByWorkspaceId(workspaceId);
        inputs.deleteByWorkspaceId(workspaceId);
        initiatives.deleteByWorkspaceId(workspaceId);
        docs.deleteByWorkspaceId(workspaceId);
        profiles.findByWorkspaceId(workspaceId).ifPresent(profiles::delete);
    }
}
