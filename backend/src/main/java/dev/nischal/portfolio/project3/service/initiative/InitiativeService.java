package dev.nischal.portfolio.project3.service.initiative;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.InitiativeRequest;
import dev.nischal.portfolio.project3.dto.request.InputRequest;
import dev.nischal.portfolio.project3.dto.response.InitiativeDetail;
import dev.nischal.portfolio.project3.dto.response.InitiativeDto;
import dev.nischal.portfolio.project3.dto.response.InputDto;
import dev.nischal.portfolio.project3.dto.response.TaskContextView;
import dev.nischal.portfolio.project3.entity.enums.InputKind;

import java.util.List;

/** Initiatives and the evidence stored under them: the memory that lets the next task reuse earlier work. */
public interface InitiativeService {

    List<InitiativeDto> list(WorkspaceId ws);

    InitiativeDto create(WorkspaceId ws, InitiativeRequest request);

    InitiativeDetail detail(WorkspaceId ws, Long id);

    void delete(WorkspaceId ws, Long id);

    InputDto addInput(WorkspaceId ws, Long initiativeId, InputRequest request);

    /** Saves text the server produced (a transcript, text read from an image) as evidence, and indexes it. */
    InputDto addInput(WorkspaceId ws, Long initiativeId, InputKind kind, String label, String content, String taskKey);

    void deleteInput(WorkspaceId ws, Long inputId);

    /** What a task would build on: earlier artifacts (those it depends on pre-selected), inputs and answers. */
    TaskContextView context(WorkspaceId ws, Long initiativeId, String taskKey);
}
