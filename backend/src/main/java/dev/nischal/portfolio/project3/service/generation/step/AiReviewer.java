package dev.nischal.portfolio.project3.service.generation.step;

import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.ValidationIssue;
import dev.nischal.portfolio.project3.service.generation.AssembledContext;
import dev.nischal.portfolio.project3.service.generation.LlmJson;
import dev.nischal.portfolio.project3.service.generation.Prompts;
import dev.nischal.portfolio.project3.service.generation.RoleContext;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Second pair of eyes: a separate LLM call reviews the draft against the guardrails, company standards and the context,
 * looking for invented facts and policy violations that pattern rules cannot see.
 */
@Component
public class AiReviewer {

    private static final int MAX_TOKENS = 1200;
    private static final String RULE = "AI review";

    /** @param call empty when no LLM was available, in which case nothing was reviewed */
    public record Review(List<ValidationIssue> issues, Optional<LlmCall> call) {
    }

    private final LlmClient llm;
    private final JsonMapper json;

    public AiReviewer(LlmClient llm, JsonMapper json) {
        this.llm = llm;
        this.json = json;
    }

    public Review review(TaskDefinition task, RoleContext role, AssembledContext context, String draft) {
        if (!llm.available()) return new Review(List.of(), Optional.empty());
        Optional<LlmCall> call = llm.complete(Prompts.reviewSystem(role), Prompts.reviewUser(task, draft, context.text()), MAX_TOKENS);
        List<ValidationIssue> issues = new ArrayList<>();
        call.flatMap(c -> LlmJson.object(json, c.response())).ifPresent(node -> {
            for (JsonNode i : node.path("issues")) {
                String message = i.path("message").asString("").strip();
                if (message.isEmpty()) continue;
                ValidationIssue.Severity severity = "ERROR".equalsIgnoreCase(i.path("severity").asString(""))
                        ? ValidationIssue.Severity.ERROR : ValidationIssue.Severity.WARNING;
                issues.add(new ValidationIssue(severity, RULE, message, ValidationIssue.Source.AI_REVIEW));
            }
        });
        return new Review(issues, call);
    }
}
