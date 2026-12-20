package dev.nischal.portfolio.project3.service.artifact.impl;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.ArtifactDao;
import dev.nischal.portfolio.project3.dao.InitiativeDao;
import dev.nischal.portfolio.project3.dto.request.AnswersRequest;
import dev.nischal.portfolio.project3.dto.request.ArtifactEditRequest;
import dev.nischal.portfolio.project3.dto.response.ArtifactDto;
import dev.nischal.portfolio.project3.dto.response.ArtifactVersionDto;
import dev.nischal.portfolio.project3.entity.Artifact;
import dev.nischal.portfolio.project3.entity.Clarification;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import dev.nischal.portfolio.project3.service.artifact.ArtifactService;
import dev.nischal.portfolio.project3.service.generation.ClarificationAnswers;
import dev.nischal.portfolio.project3.service.generation.validation.ArtifactValidator;
import dev.nischal.portfolio.project3.service.catalog.TaskCatalog;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeIndex;
import dev.nischal.portfolio.project3.service.support.Project3Mapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class ArtifactServiceImpl implements ArtifactService {

    private final ArtifactDao dao;
    private final InitiativeDao initiatives;
    private final KnowledgeIndex index;
    private final ArtifactValidator validator;
    private final TaskCatalog catalog;
    private final Project3Mapper mapper;

    public ArtifactServiceImpl(ArtifactDao dao, InitiativeDao initiatives, KnowledgeIndex index, ArtifactValidator validator,
                               TaskCatalog catalog, Project3Mapper mapper) {
        this.dao = dao;
        this.initiatives = initiatives;
        this.index = index;
        this.validator = validator;
        this.catalog = catalog;
        this.mapper = mapper;
    }

    @Override
    public ArtifactDto get(WorkspaceId ws, Long id) {
        return dto(dao.require(ws, id));
    }

    @Override
    public List<ArtifactVersionDto> versions(WorkspaceId ws, Long id) {
        return dao.versions(dao.require(ws, id).getId()).stream().map(mapper::version).toList();
    }

    @Override
    public ArtifactDto edit(WorkspaceId ws, Long id, ArtifactEditRequest r) {
        Artifact a = dao.require(ws, id);
        if (Objects.equals(a.getContent(), r.content())) return dto(a);
        return saveContent(ws, a, r.content(), r.note() == null || r.note().isBlank() ? "Edited by BA" : "Edited by BA: " + r.note());
    }

    @Override
    public ArtifactDto approve(WorkspaceId ws, Long id) {
        Artifact a = dao.require(ws, id);
        if (!mapper.validation(a.getValidationJson()).passed()) {
            throw new BusinessRuleException("Fix the validation errors before approving.");
        }
        return dto(dao.approve(a));
    }

    @Override
    public ArtifactDto restore(WorkspaceId ws, Long id, int version) {
        Artifact a = dao.require(ws, id);
        return saveContent(ws, a, dao.requireVersion(a.getId(), version).getContent(), "Restored from v" + version);
    }

    @Override
    public ArtifactDto answerOpenQuestions(WorkspaceId ws, Long id, AnswersRequest r) {
        Artifact a = dao.require(ws, id);
        List<Clarification> open = initiatives.openQuestionsOf(a.getId());
        initiatives.saveClarifications(ClarificationAnswers.apply(open, r.answers()));
        return dto(a);
    }

    /** Re-validates with the deterministic rules (no LLM for a manual edit) and re-indexes the new text. */
    private ArtifactDto saveContent(WorkspaceId ws, Artifact a, String content, String note) {
        var task = catalog.require(a.getTaskKey());
        a.setValidationJson(mapper.toJson(validator.validate(task, content, "")));
        dao.saveVersion(a, content, note, null);
        index.index(ws, a.getInitiativeId(), ChunkSource.ARTIFACT, a.getId(), a.getTitle(), content);
        return dto(a);
    }

    private ArtifactDto dto(Artifact a) {
        return mapper.artifact(a, initiatives.openQuestionsOf(a.getId()));
    }
}
