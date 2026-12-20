package dev.nischal.portfolio.project3.service.artifact;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.AnswersRequest;
import dev.nischal.portfolio.project3.dto.request.ArtifactEditRequest;
import dev.nischal.portfolio.project3.dto.response.ArtifactDto;
import dev.nischal.portfolio.project3.dto.response.ArtifactVersionDto;

import java.util.List;

/** Reading, editing, approving and versioning generated artifacts. */
public interface ArtifactService {

    ArtifactDto get(WorkspaceId ws, Long id);

    List<ArtifactVersionDto> versions(WorkspaceId ws, Long id);

    /** Saves the BA's edit as a new version; artifacts built from this one become STALE. */
    ArtifactDto edit(WorkspaceId ws, Long id, ArtifactEditRequest request);

    /** Formal sign-off of the current version. */
    ArtifactDto approve(WorkspaceId ws, Long id);

    /** Restores an older version as the newest one. */
    ArtifactDto restore(WorkspaceId ws, Long id, int version);

    /** Answers the artifact's open questions; regenerating the artifact then uses them. */
    ArtifactDto answerOpenQuestions(WorkspaceId ws, Long id, AnswersRequest request);
}
