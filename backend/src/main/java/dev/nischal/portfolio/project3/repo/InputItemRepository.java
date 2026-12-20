package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.InputItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InputItemRepository extends JpaRepository<InputItem, Long> {
    List<InputItem> findByInitiativeIdOrderByIdAsc(Long initiativeId);

    Optional<InputItem> findByIdAndWorkspaceId(Long id, String workspaceId);

    long countByInitiativeId(Long initiativeId);

    void deleteByInitiativeId(Long initiativeId);

    void deleteByWorkspaceId(String workspaceId);
}
