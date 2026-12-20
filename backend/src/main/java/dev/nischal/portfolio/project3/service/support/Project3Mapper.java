package dev.nischal.portfolio.project3.service.support;

import dev.nischal.portfolio.project3.dao.ArtifactDao;
import dev.nischal.portfolio.project3.dto.response.*;
import dev.nischal.portfolio.project3.entity.*;
import dev.nischal.portfolio.project3.service.catalog.TaskCatalog;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/** Entity to DTO conversions for the BA Copilot, in one place. */
@Component
public class Project3Mapper {

    private static final int PREVIEW = 220;

    private final TaskCatalog catalog;
    private final JsonMapper json;

    public Project3Mapper(TaskCatalog catalog, JsonMapper json) {
        this.catalog = catalog;
        this.json = json;
    }

    public ProfileDto profile(BaProfile p) {
        return new ProfileDto(p.getName(), p.getYearsExperience(), p.getRoleLevel(), p.getRoleLevel().guidance(),
                p.getJobTitle(), p.getCompany(), p.getIndustry(), p.getRegion(), p.getMethodology(), p.getTools(),
                p.getNotes(), p.getStandardsProfile(), p.getStandardsUpdatedAt(), isComplete(p));
    }

    public static boolean isComplete(BaProfile p) {
        return p.getName() != null && !p.getName().isBlank() && p.getCompany() != null && !p.getCompany().isBlank();
    }

    public KnowledgeDocDto doc(KnowledgeDoc d) {
        String c = d.getContent() == null ? "" : d.getContent();
        return new KnowledgeDocDto(d.getId(), d.getTitle(), d.getKind(), c.length(), d.getChunkCount(), preview(c), d.getCreatedAt());
    }

    public InitiativeDto initiative(Initiative i) {
        return new InitiativeDto(i.getId(), i.getName(), i.getDescription(), i.getCreatedAt());
    }

    public InputDto input(InputItem i) {
        String c = i.getContent() == null ? "" : i.getContent();
        return new InputDto(i.getId(), i.getKind(), i.getLabel(), c, c.length(), i.getTaskKey(), i.getCreatedAt());
    }

    public ArtifactSummary summary(Artifact a) {
        String taskName = catalog.all().stream().filter(t -> t.key().equals(a.getTaskKey())).map(t -> t.name())
                .findFirst().orElse(a.getTaskKey());
        return new ArtifactSummary(a.getId(), a.getTaskKey(), taskName, a.getTitle(), a.getVersion(), a.getStatus(),
                a.getStaleReason(), ArtifactDao.sourceIds(a), a.getUpdatedAt());
    }

    public ArtifactDto artifact(Artifact a, List<Clarification> openQuestions) {
        return new ArtifactDto(summary(a), a.getContent(), validation(a.getValidationJson()),
                openQuestions.stream().map(this::clarification).toList(), a.getLastRunId());
    }

    public ArtifactVersionDto version(ArtifactVersion v) {
        return new ArtifactVersionDto(v.getVersion(), v.getNote(), v.getRunId(), v.getCreatedAt(), v.getContent());
    }

    public ClarificationDto clarification(Clarification c) {
        return new ClarificationDto(c.getId(), c.getQuestion(), c.getReason(), c.getAnswer(), c.getStatus(), c.getTaskKey(),
                c.getArtifactId(), c.getRunId());
    }

    public ValidationReport validation(String stored) {
        if (stored == null || stored.isBlank()) return ValidationReport.empty();
        return json.readValue(stored, ValidationReport.class);
    }

    public String toJson(Object value) {
        return json.writeValueAsString(value);
    }

    private static String preview(String text) {
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() <= PREVIEW ? flat : flat.substring(0, PREVIEW) + "…";
    }
}
