package dev.nischal.portfolio.project3.dao;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.entity.BaProfile;
import dev.nischal.portfolio.project3.repo.BaProfileRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;

/** The BA profile of a workspace. The profile row doubles as the workspace's "last active" marker. */
@Repository
public class ProfileDao {

    private final BaProfileRepository repository;

    public ProfileDao(BaProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Optional<BaProfile> find(WorkspaceId ws) {
        return repository.findByWorkspaceId(ws.value());
    }

    /** Applies the change to the workspace's profile, creating it on first use. */
    @Transactional
    public BaProfile upsert(WorkspaceId ws, Consumer<BaProfile> change) {
        BaProfile profile = repository.findByWorkspaceId(ws.value()).orElseGet(() -> {
            BaProfile p = new BaProfile();
            p.setWorkspaceId(ws.value());
            return p;
        });
        change.accept(profile);
        profile.setLastActiveAt(Instant.now());
        return repository.save(profile);
    }

    /** Marks the workspace active so the retention clean-up keeps it. */
    @Transactional
    public void touch(WorkspaceId ws) {
        upsert(ws, p -> { });
    }
}
