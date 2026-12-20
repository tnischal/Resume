package dev.nischal.portfolio.project3.dao;

import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.entity.Clarification;
import dev.nischal.portfolio.project3.entity.Initiative;
import dev.nischal.portfolio.project3.entity.InputItem;
import dev.nischal.portfolio.project3.entity.enums.ClarificationStatus;
import dev.nischal.portfolio.project3.repo.ArtifactRepository;
import dev.nischal.portfolio.project3.repo.ArtifactVersionRepository;
import dev.nischal.portfolio.project3.repo.ClarificationRepository;
import dev.nischal.portfolio.project3.repo.GenerationRunRepository;
import dev.nischal.portfolio.project3.repo.InitiativeRepository;
import dev.nischal.portfolio.project3.repo.InputItemRepository;
import dev.nischal.portfolio.project3.repo.KnowledgeChunkRepository;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

/** Initiatives with their evidence and clarifying questions. Every lookup checks the workspace owns the row. */
@Repository
public class InitiativeDao {

    private final InitiativeRepository initiatives;
    private final InputItemRepository inputs;
    private final ClarificationRepository clarifications;
    private final ArtifactRepository artifacts;
    private final ArtifactVersionRepository versions;
    private final GenerationRunRepository runs;
    private final KnowledgeChunkRepository chunks;

    public InitiativeDao(InitiativeRepository initiatives, InputItemRepository inputs, ClarificationRepository clarifications,
                         ArtifactRepository artifacts, ArtifactVersionRepository versions, GenerationRunRepository runs,
                         KnowledgeChunkRepository chunks) {
        this.initiatives = initiatives;
        this.inputs = inputs;
        this.clarifications = clarifications;
        this.artifacts = artifacts;
        this.versions = versions;
        this.runs = runs;
        this.chunks = chunks;
    }

    // ---------- initiatives

    @Transactional
    public Initiative save(Initiative initiative) {
        return initiatives.save(initiative);
    }

    @Transactional(readOnly = true)
    public List<Initiative> list(WorkspaceId ws) {
        return initiatives.findByWorkspaceIdOrderByIdDesc(ws.value());
    }

    @Transactional(readOnly = true)
    public long count(WorkspaceId ws) {
        return initiatives.countByWorkspaceId(ws.value());
    }

    @Transactional(readOnly = true)
    public Initiative require(WorkspaceId ws, Long id) {
        return initiatives.findByIdAndWorkspaceId(id, ws.value()).orElseThrow(() -> new NotFoundException("Initiative", id));
    }

    /** Deletes the initiative and everything stored under it. */
    @Transactional
    public void delete(Initiative initiative) {
        Long id = initiative.getId();
        for (var a : artifacts.findByInitiativeIdOrderByIdAsc(id)) {
            versions.deleteByArtifactId(a.getId());
            chunks.deleteBySourceTypeAndSourceId(ChunkSource.ARTIFACT, a.getId());
        }
        for (var i : inputs.findByInitiativeIdOrderByIdAsc(id)) chunks.deleteBySourceTypeAndSourceId(ChunkSource.INPUT, i.getId());
        artifacts.deleteByInitiativeId(id);
        inputs.deleteByInitiativeId(id);
        clarifications.deleteByInitiativeId(id);
        runs.deleteByInitiativeId(id);
        initiatives.delete(initiative);
    }

    // ---------- inputs

    @Transactional
    public InputItem saveInput(InputItem input) {
        return inputs.save(input);
    }

    @Transactional(readOnly = true)
    public List<InputItem> inputs(Long initiativeId) {
        return inputs.findByInitiativeIdOrderByIdAsc(initiativeId);
    }

    @Transactional(readOnly = true)
    public long countInputs(Long initiativeId) {
        return inputs.countByInitiativeId(initiativeId);
    }

    @Transactional(readOnly = true)
    public InputItem requireInput(WorkspaceId ws, Long id) {
        return inputs.findByIdAndWorkspaceId(id, ws.value()).orElseThrow(() -> new NotFoundException("Input", id));
    }

    @Transactional
    public void deleteInput(InputItem input) {
        chunks.deleteBySourceTypeAndSourceId(ChunkSource.INPUT, input.getId());
        inputs.delete(input);
    }

    // ---------- clarifications

    @Transactional
    public List<Clarification> saveClarifications(Collection<Clarification> items) {
        return clarifications.saveAll(items);
    }

    @Transactional(readOnly = true)
    public List<Clarification> clarifications(Long initiativeId) {
        return clarifications.findByInitiativeIdOrderByIdAsc(initiativeId);
    }

    @Transactional(readOnly = true)
    public List<Clarification> clarificationsOfRun(Long runId) {
        return clarifications.findByRunIdOrderByIdAsc(runId);
    }

    @Transactional(readOnly = true)
    public List<Clarification> openQuestionsOf(Long artifactId) {
        return clarifications.findByArtifactIdAndStatus(artifactId, ClarificationStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public Clarification requireClarification(WorkspaceId ws, Long id) {
        return clarifications.findByIdAndWorkspaceId(id, ws.value()).orElseThrow(() -> new NotFoundException("Question", id));
    }

    /** Questions still open on an artifact are replaced when a new version is written. */
    @Transactional
    public void dropOpenQuestions(Long artifactId) {
        clarifications.deleteAll(clarifications.findByArtifactIdAndStatus(artifactId, ClarificationStatus.OPEN));
    }
}
