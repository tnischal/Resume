package dev.nischal.portfolio.project3.service.knowledge;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.DocRequest;
import dev.nischal.portfolio.project3.dto.response.KnowledgeDocDto;

import java.util.List;

/** Company documents: policies, guardrails, templates, standards, glossaries and references. */
public interface KnowledgeService {

    List<KnowledgeDocDto> list(WorkspaceId ws);

    /** Saves and indexes the document for retrieval. */
    KnowledgeDocDto add(WorkspaceId ws, DocRequest request);

    String content(WorkspaceId ws, Long id);

    void delete(WorkspaceId ws, Long id);
}
