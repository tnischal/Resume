package dev.nischal.portfolio.project3.dao;

import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.entity.GenerationRun;
import dev.nischal.portfolio.project3.repo.GenerationRunRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class RunDao {

    private final GenerationRunRepository runs;

    public RunDao(GenerationRunRepository runs) {
        this.runs = runs;
    }

    @Transactional
    public GenerationRun save(GenerationRun run) {
        return runs.save(run);
    }

    @Transactional(readOnly = true)
    public GenerationRun require(WorkspaceId ws, Long id) {
        return runs.findByIdAndWorkspaceId(id, ws.value()).orElseThrow(() -> new NotFoundException("Run", id));
    }
}
