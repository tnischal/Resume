package dev.nischal.portfolio.project3.service.sample;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.response.InitiativeDto;

/** Fills an empty workspace with a fictional BA, company documents and an initiative, so a visitor can try it at once. */
public interface SampleWorkspaceService {

    /** Returns the sample initiative. Replaces the profile and adds documents; existing initiatives are kept. */
    InitiativeDto load(WorkspaceId ws);
}
