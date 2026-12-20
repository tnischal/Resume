package dev.nischal.portfolio.supportagent.agent;

import dev.nischal.portfolio.supportagent.trace.DbChange;
import dev.nischal.portfolio.supportagent.trace.TraceEvent;

import java.util.List;
import java.util.Map;

public record AgentResult(String conversationId, String reply, String replySource, String decision,
                          List<DbChange> dbChanges, List<TraceEvent> trace, Map<String, Object> stats) {
}
