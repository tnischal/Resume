package dev.nischal.portfolio.resume.api;

import dev.nischal.portfolio.resume.dto.ResumeDto;
import dev.nischal.portfolio.resume.service.ResumeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Homepage content. */
@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private final ResumeService resume;

    public ResumeController(ResumeService resume) {
        this.resume = resume;
    }

    @GetMapping
    public ResumeDto get() {
        return resume.resume();
    }
}
