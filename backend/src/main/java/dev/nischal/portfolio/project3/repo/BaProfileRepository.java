package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.BaProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BaProfileRepository extends JpaRepository<BaProfile, Long> {
    Optional<BaProfile> findByWorkspaceId(String workspaceId);

    List<BaProfile> findByLastActiveAtBefore(Instant cutoff);
}
