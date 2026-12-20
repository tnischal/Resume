package dev.nischal.portfolio.project3.service.research;

import dev.nischal.portfolio.common.web.SseStreamer.EventSink;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.response.StandardsResult;

/**
 * Researches the standards a BA at the profile's company is expected to follow (web search when available) and drafts
 * a company standards profile for the BA to review. Nothing is saved until the BA saves it.
 */
public interface StandardsResearchService {

    StandardsResult research(WorkspaceId ws, EventSink sink);
}
