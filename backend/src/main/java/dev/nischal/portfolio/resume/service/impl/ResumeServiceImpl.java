package dev.nischal.portfolio.resume.service.impl;

import dev.nischal.portfolio.resume.dto.ResumeDto;
import dev.nischal.portfolio.resume.repo.ResumeRepository;
import dev.nischal.portfolio.resume.service.ResumeService;
import org.springframework.stereotype.Service;

/** The resume never changes while the app runs, so it is read once and kept. */
@Service
public class ResumeServiceImpl implements ResumeService {

    private final ResumeDto resume;

    public ResumeServiceImpl(ResumeRepository repository) {
        this.resume = repository.load();
    }

    @Override
    public ResumeDto resume() {
        return resume;
    }
}
