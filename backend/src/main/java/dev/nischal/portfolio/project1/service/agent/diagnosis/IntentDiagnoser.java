package dev.nischal.portfolio.project1.service.agent.diagnosis;

import dev.nischal.portfolio.project1.service.agent.model.AgentContext;
import dev.nischal.portfolio.project1.service.agent.model.Outcome;

/**
 * Root-cause analysis for one kind of non-money question. Each intent gets its own class,
 * so supporting a new question type means adding a diagnoser, not editing a switch.
 */
public interface IntentDiagnoser {

    boolean supports(String intent);

    /** Called with a resolved order (except for the general fallback). */
    Outcome diagnose(AgentContext ctx);
}
