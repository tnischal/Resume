package dev.nischal.portfolio.supportagent.trace;

import java.time.Instant;

/**
 * One step of the "behind the scenes" timeline.
 *
 * @param stage   id of the node in the flow diagram (input, guardrails, nlu, tools, policy, diagnosis, trust, risk, decision, actions, reply)
 * @param status  ok | info | warn | error, which drives the color in the UI
 * @param data    raw payload for the inspector (tool JSON, prompt, SQL, scores...)
 */
public record TraceEvent(int seq, String stage, String title, String summary, String status,
                         long durationMs, Object data, Instant at) {
}
