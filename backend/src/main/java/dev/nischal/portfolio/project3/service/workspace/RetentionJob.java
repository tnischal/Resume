package dev.nischal.portfolio.project3.service.workspace;

import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.dao.WorkspaceDao;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Deletes demo workspaces nobody has used for {@code retentionDays}, so the public site keeps no stale data. */
@Slf4j
@Component
public class RetentionJob {

    private final WorkspaceDao workspaces;
    private final BaCopilotProperties props;

    public RetentionJob(WorkspaceDao workspaces, BaCopilotProperties props) {
        this.workspaces = workspaces;
        this.props = props;
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT10M")
    public void purgeIdleWorkspaces() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(props.retentionDays()));
        var idle = workspaces.idleSince(cutoff);
        idle.forEach(workspaces::deleteAll);
        if (!idle.isEmpty()) log.info("BA Copilot: deleted {} idle workspace(s)", idle.size());
    }
}
