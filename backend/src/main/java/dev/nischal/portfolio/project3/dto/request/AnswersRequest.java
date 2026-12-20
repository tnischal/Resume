package dev.nischal.portfolio.project3.dto.request;

import java.util.Map;

/** Answers to clarifying questions, by question id. A blank answer marks the question as skipped. */
public record AnswersRequest(Map<Long, String> answers) {
    public AnswersRequest {
        answers = answers == null ? Map.of() : Map.copyOf(answers);
    }
}
