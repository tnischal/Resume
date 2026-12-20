package dev.nischal.portfolio.project3.dao;

import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.entity.Artifact;
import dev.nischal.portfolio.project3.entity.ArtifactVersion;
import dev.nischal.portfolio.project3.entity.enums.ArtifactStatus;
import dev.nischal.portfolio.project3.repo.ArtifactRepository;
import dev.nischal.portfolio.project3.repo.ArtifactVersionRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Artifacts and their version history. Every content change writes a version snapshot and marks the artifacts built
 * from this one as STALE, so the BA knows what to refresh.
 */
@Repository
public class ArtifactDao {

    private final ArtifactRepository artifacts;
    private final ArtifactVersionRepository versions;

    public ArtifactDao(ArtifactRepository artifacts, ArtifactVersionRepository versions) {
        this.artifacts = artifacts;
        this.versions = versions;
    }

    @Transactional(readOnly = true)
    public Artifact require(WorkspaceId ws, Long id) {
        return artifacts.findByIdAndWorkspaceId(id, ws.value()).orElseThrow(() -> new NotFoundException("Artifact", id));
    }

    @Transactional(readOnly = true)
    public List<Artifact> byInitiative(Long initiativeId) {
        return artifacts.findByInitiativeIdOrderByIdAsc(initiativeId);
    }

    /**
     * Saves new content as the next version (version 1 for a new artifact) and returns the artifacts made stale by it.
     */
    @Transactional
    public List<Artifact> saveVersion(Artifact artifact, String content, String note, Long runId) {
        artifact.setContent(content);
        artifact.setVersion(artifact.getVersion() + 1);
        artifact.setStatus(ArtifactStatus.DRAFT);
        artifact.setStaleReason(null);
        artifact.setUpdatedAt(Instant.now());
        if (runId != null) artifact.setLastRunId(runId);
        Artifact saved = artifacts.save(artifact);
        snapshot(saved, note, runId);
        return saved.getVersion() > 1 ? markDependentsStale(saved) : List.of();
    }

    @Transactional
    public Artifact approve(Artifact artifact) {
        artifact.setStatus(ArtifactStatus.APPROVED);
        artifact.setStaleReason(null);
        artifact.setUpdatedAt(Instant.now());
        Artifact saved = artifacts.save(artifact);
        snapshot(saved, "Approved (signed off)", null);
        return saved;
    }

    @Transactional
    public Artifact save(Artifact artifact) {
        return artifacts.save(artifact);
    }

    @Transactional(readOnly = true)
    public List<ArtifactVersion> versions(Long artifactId) {
        return versions.findByArtifactIdOrderByVersionDesc(artifactId);
    }

    @Transactional(readOnly = true)
    public ArtifactVersion requireVersion(Long artifactId, int version) {
        return versions.findByArtifactIdAndVersion(artifactId, version)
                .orElseThrow(() -> new NotFoundException("Version", version));
    }

    public static List<Long> sourceIds(Artifact artifact) {
        String ids = artifact.getSourceArtifactIds();
        if (ids == null || ids.isBlank()) return List.of();
        return Arrays.stream(ids.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(Long::valueOf).toList();
    }

    private void snapshot(Artifact a, String note, Long runId) {
        ArtifactVersion v = versions.findByArtifactIdAndVersion(a.getId(), a.getVersion()).orElseGet(ArtifactVersion::new);
        v.setWorkspaceId(a.getWorkspaceId());
        v.setArtifactId(a.getId());
        v.setVersion(a.getVersion());
        v.setContent(a.getContent());
        v.setNote(v.getNote() == null ? note : v.getNote() + " · " + note);
        v.setRunId(runId != null ? runId : v.getRunId());
        versions.save(v);
    }

    private List<Artifact> markDependentsStale(Artifact changed) {
        List<Artifact> stale = artifacts.findByInitiativeIdOrderByIdAsc(changed.getInitiativeId()).stream()
                .filter(a -> !Objects.equals(a.getId(), changed.getId()) && sourceIds(a).contains(changed.getId()))
                .toList();
        String reason = changed.getTitle() + " changed to v" + changed.getVersion() + " after this was made.";
        stale.forEach(a -> {
            a.setStatus(ArtifactStatus.STALE);
            a.setStaleReason(reason);
        });
        return artifacts.saveAll(stale);
    }
}
