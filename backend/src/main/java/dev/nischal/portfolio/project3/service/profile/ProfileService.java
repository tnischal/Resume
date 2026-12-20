package dev.nischal.portfolio.project3.service.profile;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.ProfileRequest;
import dev.nischal.portfolio.project3.dto.response.ProfileDto;

import java.util.Optional;

/** The BA's profile: who they are, their seniority, and the company standards they work by. */
public interface ProfileService {

    Optional<ProfileDto> get(WorkspaceId ws);

    ProfileDto save(WorkspaceId ws, ProfileRequest request);

    ProfileDto saveStandards(WorkspaceId ws, String markdown);
}
