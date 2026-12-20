package dev.nischal.portfolio.project3.repo;

import dev.nischal.portfolio.project3.entity.ArtifactVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArtifactVersionRepository extends JpaRepository<ArtifactVersion, Long> {
    List<ArtifactVersion> findByArtifactIdOrderByVersionDesc(Long artifactId);

    Optional<ArtifactVersion> findByArtifactIdAndVersion(Long artifactId, int version);

    void deleteByArtifactId(Long artifactId);

    void deleteByWorkspaceId(String workspaceId);
}
