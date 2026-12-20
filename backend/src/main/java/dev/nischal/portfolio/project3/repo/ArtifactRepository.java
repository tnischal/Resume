package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.Artifact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArtifactRepository extends JpaRepository<Artifact, Long> {
    List<Artifact> findByInitiativeIdOrderByIdAsc(Long initiativeId);

    Optional<Artifact> findByIdAndWorkspaceId(Long id, String workspaceId);

    void deleteByInitiativeId(Long initiativeId);

    void deleteByWorkspaceId(String workspaceId);
}
