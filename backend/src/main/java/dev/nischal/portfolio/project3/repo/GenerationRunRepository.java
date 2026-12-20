package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.GenerationRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GenerationRunRepository extends JpaRepository<GenerationRun, Long> {
    Optional<GenerationRun> findByIdAndWorkspaceId(Long id, String workspaceId);

    void deleteByInitiativeId(Long initiativeId);

    void deleteByWorkspaceId(String workspaceId);
}
