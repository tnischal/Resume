package dev.nischal.portfolio.project3.service.initiative.impl;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.ArtifactDao;
import dev.nischal.portfolio.project3.dao.InitiativeDao;
import dev.nischal.portfolio.project3.dao.ProfileDao;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.request.InitiativeRequest;
import dev.nischal.portfolio.project3.dto.request.InputRequest;
import dev.nischal.portfolio.project3.dto.response.*;
import dev.nischal.portfolio.project3.entity.Artifact;
import dev.nischal.portfolio.project3.entity.Initiative;
import dev.nischal.portfolio.project3.entity.InputItem;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import dev.nischal.portfolio.project3.entity.enums.ClarificationStatus;
import dev.nischal.portfolio.project3.entity.enums.InputKind;
import dev.nischal.portfolio.project3.service.catalog.TaskCatalog;
import dev.nischal.portfolio.project3.service.initiative.InitiativeService;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeIndex;
import dev.nischal.portfolio.project3.service.support.Project3Mapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class InitiativeServiceImpl implements InitiativeService {

    private static final String GOAL_FIELD = "goal";

    private final InitiativeDao dao;
    private final ArtifactDao artifacts;
    private final ProfileDao profiles;
    private final KnowledgeIndex index;
    private final TaskCatalog catalog;
    private final Project3Mapper mapper;
    private final BaCopilotProperties props;

    public InitiativeServiceImpl(InitiativeDao dao, ArtifactDao artifacts, ProfileDao profiles, KnowledgeIndex index,
                                 TaskCatalog catalog, Project3Mapper mapper, BaCopilotProperties props) {
        this.dao = dao;
        this.artifacts = artifacts;
        this.profiles = profiles;
        this.index = index;
        this.catalog = catalog;
        this.mapper = mapper;
        this.props = props;
    }

    @Override
    public List<InitiativeDto> list(WorkspaceId ws) {
        return dao.list(ws).stream().map(mapper::initiative).toList();
    }

    @Override
    public InitiativeDto create(WorkspaceId ws, InitiativeRequest r) {
        if (dao.count(ws) >= props.maxInitiatives()) {
            throw new BusinessRuleException("This workspace already has " + props.maxInitiatives() + " initiatives. Delete one first.");
        }
        profiles.touch(ws);
        Initiative i = new Initiative();
        i.setWorkspaceId(ws.value());
        i.setName(r.name().strip());
        i.setDescription(r.description());
        return mapper.initiative(dao.save(i));
    }

    @Override
    public InitiativeDetail detail(WorkspaceId ws, Long id) {
        Initiative i = dao.require(ws, id);
        return new InitiativeDetail(mapper.initiative(i),
                dao.inputs(id).stream().map(mapper::input).toList(),
                artifacts.byInitiative(id).stream().map(mapper::summary).toList(),
                dao.clarifications(id).stream().map(mapper::clarification).toList());
    }

    @Override
    public void delete(WorkspaceId ws, Long id) {
        dao.delete(dao.require(ws, id));
    }

    @Override
    public InputDto addInput(WorkspaceId ws, Long initiativeId, InputRequest r) {
        InputKind kind = r.kind() == InputKind.FILE ? InputKind.FILE : InputKind.TEXT;
        return addInput(ws, initiativeId, kind, r.label(), r.content(), r.taskKey());
    }

    @Override
    public InputDto addInput(WorkspaceId ws, Long initiativeId, InputKind kind, String label, String content, String taskKey) {
        Initiative initiative = dao.require(ws, initiativeId);
        String text = content == null ? "" : content.strip();
        if (text.isEmpty()) throw new IllegalArgumentException("The input is empty.");
        if (text.length() > props.maxInputChars()) {
            throw new IllegalArgumentException("The input is too long (max " + props.maxInputChars() + " characters).");
        }
        if (dao.countInputs(initiativeId) >= props.maxInputsPerInitiative()) {
            throw new BusinessRuleException("This initiative already has " + props.maxInputsPerInitiative() + " inputs. Delete some first.");
        }
        profiles.touch(ws);
        InputItem item = new InputItem();
        item.setWorkspaceId(ws.value());
        item.setInitiativeId(initiative.getId());
        item.setKind(kind);
        item.setLabel(label == null || label.isBlank() ? defaultLabel(kind) : label.strip());
        item.setContent(text);
        item.setTaskKey(taskKey);
        item = dao.saveInput(item);
        index.index(ws, initiativeId, ChunkSource.INPUT, item.getId(), item.getLabel(), text);
        return mapper.input(item);
    }

    @Override
    public void deleteInput(WorkspaceId ws, Long inputId) {
        dao.deleteInput(dao.requireInput(ws, inputId));
    }

    @Override
    public TaskContextView context(WorkspaceId ws, Long initiativeId, String taskKey) {
        Initiative initiative = dao.require(ws, initiativeId);
        TaskDefinition task = catalog.require(taskKey);
        List<Artifact> all = artifacts.byInitiative(initiativeId);
        List<Long> suggested = all.stream().filter(a -> task.buildsOn().contains(a.getTaskKey())).map(Artifact::getId).toList();
        int answered = (int) dao.clarifications(initiativeId).stream()
                .filter(c -> c.getStatus() == ClarificationStatus.ANSWERED).count();
        List<InputItem> inputs = dao.inputs(initiativeId);
        Map<String, String> previous = new HashMap<>();
        inputs.stream().filter(i -> i.getKind() == InputKind.FIELD && i.getFieldKey() != null)
                .forEach(i -> previous.put(i.getFieldKey(), i.getContent()));   // oldest first, so the latest wins
        if (task.field(GOAL_FIELD).isPresent() && initiative.getDescription() != null && !initiative.getDescription().isBlank()) {
            previous.putIfAbsent(GOAL_FIELD, initiative.getDescription());   // the initiative's description is its goal until the BA says otherwise
        }
        return new TaskContextView(taskKey, all.stream().map(mapper::summary).toList(), suggested,
                inputs.stream().filter(i -> i.getKind() != InputKind.FIELD).map(mapper::input).toList(), answered, previous);
    }

    private static String defaultLabel(InputKind kind) {
        return switch (kind) {
            case AUDIO_TRANSCRIPT -> "Audio transcript";
            case IMAGE_EXTRACT -> "Image notes";
            case FILE -> "File";
            case FIELD -> "Task input";
            case TEXT -> "Notes";
        };
    }
}
