package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.KnowledgeDoc;
import dev.nischal.portfolio.project3.entity.enums.DocKind;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KnowledgeDocRepository extends JpaRepository<KnowledgeDoc, Long> {
    List<KnowledgeDoc> findByWorkspaceIdOrderByIdAsc(String workspaceId);

    List<KnowledgeDoc> findByWorkspaceIdAndKindOrderByIdAsc(String workspaceId, DocKind kind);

    Optional<KnowledgeDoc> findByIdAndWorkspaceId(Long id, String workspaceId);

    long countByWorkspaceId(String workspaceId);

    void deleteByWorkspaceId(String workspaceId);
}
