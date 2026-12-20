package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.project3.entity.Clarification;
import dev.nischal.portfolio.project3.entity.enums.ClarificationStatus;

import java.util.List;
import java.util.Map;

/** Applies the BA's answers to questions: an answer marks it ANSWERED, a blank one SKIPPED, a missing one stays OPEN. */
public final class ClarificationAnswers {

    private static final int MAX_ANSWER = 4000;

    private ClarificationAnswers() {
    }

    public static List<Clarification> apply(List<Clarification> questions, Map<Long, String> answers) {
        for (Clarification q : questions) {
            if (!answers.containsKey(q.getId())) continue;
            String a = answers.get(q.getId());
            if (a == null || a.isBlank()) {
                q.setStatus(ClarificationStatus.SKIPPED);
                q.setAnswer(null);
            } else {
                q.setStatus(ClarificationStatus.ANSWERED);
                q.setAnswer(a.length() > MAX_ANSWER ? a.substring(0, MAX_ANSWER) : a.strip());
            }
        }
        return questions;
    }
}
