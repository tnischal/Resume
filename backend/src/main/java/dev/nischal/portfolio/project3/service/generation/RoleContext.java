package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.project3.entity.enums.RoleLevel;

import java.util.List;
import java.util.Map;

/**
 * Who the agent works for and the rules it works by, sent as the system context of every task.
 *
 * @param profileBlock   the BA, company, methodology and the seniority guidance
 * @param standards      the company standards profile (researched, then reviewed by the BA)
 * @param guardrails     every guardrail document, in full up to the configured size
 * @param guardrailDocIds documents already sent in full, so retrieval does not repeat them
 */
public record RoleContext(String baName, RoleLevel level, String company, String methodology, String profileBlock,
                          String standards, String guardrails, List<Long> guardrailDocIds) {

    public Map<String, Object> traceView() {
        return Map.of("roleLevel", level, "guidance", level.guidance(), "profile", profileBlock,
                "standardsChars", standards.length(), "guardrailChars", guardrails.length(), "guardrailDocs", guardrailDocIds);
    }
}
