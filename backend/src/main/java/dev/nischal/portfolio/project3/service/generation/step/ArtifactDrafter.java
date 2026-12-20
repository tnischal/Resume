package dev.nischal.portfolio.project3.service.generation.step;

import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.common.llm.LlmRequest;
import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.service.generation.AssembledContext;
import dev.nischal.portfolio.project3.service.generation.Prompts;
import dev.nischal.portfolio.project3.service.generation.RoleContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Writes the deliverable with the LLM, using the task's template, the role context and the assembled context.
 * Without an LLM (no key, budget spent, or a failure) it falls back to {@link TemplateDrafter}, so the flow always
 * completes.
 */
@Component
public class ArtifactDrafter {

    /** @param method "llm", "llm + web search" or "template (no LLM)" */
    public record Draft(String markdown, String method, Optional<LlmCall> call) {
    }

    private final LlmClient llm;
    private final TemplateDrafter template;
    private final BaCopilotProperties props;

    public ArtifactDrafter(LlmClient llm, TemplateDrafter template, BaCopilotProperties props) {
        this.llm = llm;
        this.template = template;
        this.props = props;
    }

    public Draft draft(TaskDefinition task, RoleContext role, AssembledContext context, String title) {
        LlmRequest request = LlmRequest.text(Prompts.draftSystem(role, task, title), Prompts.draftUser(task, context.text()),
                props.draftMaxTokens());
        if (task.webResearch()) {
            Optional<LlmCall> call = complete(request.withWebSearch());
            if (call.isPresent()) return new Draft(clean(call.get().response()), "llm + web search", call);
        }
        Optional<LlmCall> call = complete(request);
        return call.map(c -> new Draft(clean(c.response()), "llm", call))
                .orElseGet(() -> new Draft(template.draft(task, context, title), "template (no LLM)", Optional.empty()));
    }

    /** Asks the LLM to fix the listed issues; empty when no LLM is available. */
    public Optional<Draft> revise(TaskDefinition task, RoleContext role, AssembledContext context, String title,
                                  String current, List<String> issues) {
        LlmRequest request = LlmRequest.text(Prompts.draftSystem(role, task, title),
                Prompts.reviseUser(task, current, issues, context.text()), props.draftMaxTokens());
        return complete(request).map(c -> new Draft(clean(c.response()), "llm revision", Optional.of(c)));
    }

    private Optional<LlmCall> complete(LlmRequest request) {
        return llm.available() ? llm.complete(request) : Optional.empty();
    }

    /** Some models wrap the whole document in a ```markdown fence; remove it. */
    static String clean(String reply) {
        String s = reply.strip();
        if (s.startsWith("```")) {
            int firstNewline = s.indexOf('\n');
            if (firstNewline > 0 && s.endsWith("```")) s = s.substring(firstNewline + 1, s.length() - 3).strip();
        }
        return s;
    }
}
