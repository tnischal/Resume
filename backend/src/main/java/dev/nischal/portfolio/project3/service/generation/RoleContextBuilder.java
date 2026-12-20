package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.KnowledgeDao;
import dev.nischal.portfolio.project3.dao.ProfileDao;
import dev.nischal.portfolio.project3.entity.BaProfile;
import dev.nischal.portfolio.project3.entity.KnowledgeDoc;
import dev.nischal.portfolio.project3.entity.enums.DocKind;
import dev.nischal.portfolio.project3.service.support.Project3Mapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Builds the system context from the BA profile, the company standards profile and the guardrail documents. */
@Component
public class RoleContextBuilder {

    private static final int MAX_STANDARDS_CHARS = 6_000;

    private final ProfileDao profiles;
    private final KnowledgeDao knowledge;
    private final BaCopilotProperties props;

    public RoleContextBuilder(ProfileDao profiles, KnowledgeDao knowledge, BaCopilotProperties props) {
        this.profiles = profiles;
        this.knowledge = knowledge;
        this.props = props;
    }

    public RoleContext build(WorkspaceId ws) {
        BaProfile p = profiles.find(ws).filter(Project3Mapper::isComplete)
                .orElseThrow(() -> new BusinessRuleException("Fill in your BA profile (name and company) first."));
        String profile = """
                - Name: %s%s
                - Experience: %s years, %s level. %s
                - Company: %s%s%s
                - Methodology: %s
                - Tools: %s%s""".formatted(p.getName(), opt(", ", p.getJobTitle()),
                trim(p.getYearsExperience()), p.getRoleLevel(), p.getRoleLevel().guidance(),
                p.getCompany(), opt(" (industry: ", p.getIndustry(), ")"), opt(", region: ", p.getRegion()),
                blank(p.getMethodology()) ? "not specified (default to Agile Scrum)" : p.getMethodology(),
                blank(p.getTools()) ? "not specified" : p.getTools(),
                blank(p.getNotes()) ? "" : "\n- Notes from the BA: " + p.getNotes());
        String standards = cut(p.getStandardsProfile() == null ? "" : p.getStandardsProfile(), MAX_STANDARDS_CHARS);

        StringBuilder guardrails = new StringBuilder();
        List<Long> ids = new ArrayList<>();
        for (KnowledgeDoc g : knowledge.docs(ws, DocKind.GUARDRAIL)) {
            if (guardrails.length() >= props.maxGuardrailChars()) break;
            guardrails.append("### ").append(g.getTitle()).append(" (D").append(g.getId()).append(")\n")
                    .append(g.getContent()).append("\n\n");
            ids.add(g.getId());
        }
        return new RoleContext(p.getName(), p.getRoleLevel(), p.getCompany(), p.getMethodology(), profile, standards,
                cut(guardrails.toString().strip(), props.maxGuardrailChars()), ids);
    }

    private static String trim(double years) {
        return years == Math.rint(years) ? String.valueOf((long) years) : String.valueOf(years);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String opt(String prefix, String value) {
        return opt(prefix, value, "");
    }

    private static String opt(String prefix, String value, String suffix) {
        return blank(value) ? "" : prefix + value + suffix;
    }

    static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "\n[... cut to " + max + " characters]";
    }
}
