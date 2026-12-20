package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.Initiative;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InitiativeRepository extends JpaRepository<Initiative, Long> {
    List<Initiative> findByWorkspaceIdOrderByIdDesc(String workspaceId);

    Optional<Initiative> findByIdAndWorkspaceId(Long id, String workspaceId);

    long countByWorkspaceId(String workspaceId);

    void deleteByWorkspaceId(String workspaceId);
}
