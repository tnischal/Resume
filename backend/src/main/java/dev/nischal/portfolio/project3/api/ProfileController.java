package dev.nischal.portfolio.project3.api;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.ProfileRequest;
import dev.nischal.portfolio.project3.dto.request.StandardsRequest;
import dev.nischal.portfolio.project3.dto.response.InitiativeDto;
import dev.nischal.portfolio.project3.dto.response.ProfileDto;
import dev.nischal.portfolio.project3.service.profile.ProfileService;
import dev.nischal.portfolio.project3.service.sample.SampleWorkspaceService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** The BA profile, the company standards profile, and the sample workspace. */
@RestController
@RequestMapping("/api/p3")
public class ProfileController {

    private final ProfileService profiles;
    private final SampleWorkspaceService sample;

    public ProfileController(ProfileService profiles, SampleWorkspaceService sample) {
        this.profiles = profiles;
        this.sample = sample;
    }

    /** 204 when the workspace has no profile yet. */
    @GetMapping("/profile")
    public ResponseEntity<ProfileDto> get(WorkspaceId ws) {
        return profiles.get(ws).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/profile")
    public ProfileDto save(WorkspaceId ws, @Valid @RequestBody ProfileRequest request) {
        return profiles.save(ws, request);
    }

    @PutMapping("/profile/standards")
    public ProfileDto saveStandards(WorkspaceId ws, @Valid @RequestBody StandardsRequest request) {
        return profiles.saveStandards(ws, request.markdown());
    }

    @PostMapping("/sample")
    public InitiativeDto loadSample(WorkspaceId ws) {
        return sample.load(ws);
    }
}
