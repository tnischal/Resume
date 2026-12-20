package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.Clarification;
import dev.nischal.portfolio.project3.entity.enums.ClarificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClarificationRepository extends JpaRepository<Clarification, Long> {
    List<Clarification> findByInitiativeIdOrderByIdAsc(Long initiativeId);

    List<Clarification> findByRunIdOrderByIdAsc(Long runId);

    List<Clarification> findByArtifactIdAndStatus(Long artifactId, ClarificationStatus status);

    Optional<Clarification> findByIdAndWorkspaceId(Long id, String workspaceId);

    void deleteByInitiativeId(Long initiativeId);

    void deleteByWorkspaceId(String workspaceId);
}
