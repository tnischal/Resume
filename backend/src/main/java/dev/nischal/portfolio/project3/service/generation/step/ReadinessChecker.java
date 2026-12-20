package dev.nischal.portfolio.project3.service.generation.step;

import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.service.generation.AssembledContext;
import dev.nischal.portfolio.project3.service.generation.LlmJson;
import dev.nischal.portfolio.project3.service.generation.Prompts;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Human in the loop, before drafting: asks the LLM whether the essential facts for this task are in the context, and
 * turns what is missing into a few clarifying questions for the BA.
 */
@Component
public class ReadinessChecker {

    private static final int MAX_TOKENS = 900;

    public record Question(String question, String why) {
    }

    /** @param call the LLM call, empty when no LLM was available (then nothing is asked) */
    public record Readiness(List<Question> questions, List<String> assumptions, Optional<LlmCall> call) {
    }

    private final LlmClient llm;
    private final JsonMapper json;
    private final BaCopilotProperties props;

    public ReadinessChecker(LlmClient llm, JsonMapper json, BaCopilotProperties props) {
        this.llm = llm;
        this.json = json;
        this.props = props;
    }

    public Readiness check(TaskDefinition task, AssembledContext context) {
        if (!llm.available()) return new Readiness(List.of(), List.of(), Optional.empty());
        Optional<LlmCall> call = llm.complete(Prompts.readinessSystem(task, props.maxQuestions()), context.text(), MAX_TOKENS);
        List<Question> questions = new ArrayList<>();
        List<String> assumptions = new ArrayList<>();
        call.flatMap(c -> LlmJson.object(json, c.response())).ifPresent(node -> {
            for (JsonNode q : node.path("questions")) {
                String text = q.path("question").asString("").strip();
                if (!text.isEmpty() && questions.size() < props.maxQuestions()) questions.add(new Question(text, q.path("why").asString("")));
            }
            for (JsonNode a : node.path("assumptions")) {
                String text = a.asString("").strip();
                if (!text.isEmpty()) assumptions.add(text);
            }
            if (node.path("ready").asBoolean(false)) questions.clear();
        });
        return new Readiness(questions, assumptions, call);
    }
}
