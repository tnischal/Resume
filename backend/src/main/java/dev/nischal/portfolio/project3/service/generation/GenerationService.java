package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.common.web.SseStreamer.EventSink;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.AnswersRequest;
import dev.nischal.portfolio.project3.dto.request.RunRequest;
import dev.nischal.portfolio.project3.dto.response.RunResult;
import dev.nischal.portfolio.project3.dto.response.RunView;

/**
 * The generate pipeline: role context, initiative memory, retrieval, clarifying questions (human in the loop), draft,
 * rule validation, AI review, revision, save. Each step is streamed to {@code sink} as a {@code step} event.
 */
public interface GenerationService {

    RunResult start(WorkspaceId ws, Long initiativeId, RunRequest request, EventSink sink);

    /** Continues a run that paused for questions, with the BA's answers. */
    RunResult resume(WorkspaceId ws, Long runId, AnswersRequest answers, EventSink sink);

    RunView run(WorkspaceId ws, Long runId);
}
