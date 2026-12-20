package dev.nischal.portfolio.resume.dto;

import java.util.List;

/** Everything the homepage shows. */
public record ResumeDto(Profile profile, List<Highlight> highlights, List<SkillGroup> skills,
                        List<Job> experience, Education education) {
}
