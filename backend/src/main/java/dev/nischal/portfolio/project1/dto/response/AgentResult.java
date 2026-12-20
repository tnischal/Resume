package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.dto.DbChange;
import dev.nischal.portfolio.project1.dto.TraceEvent;

import java.util.List;
import java.util.Map;

/** Result of one customer message: the reply, the decision, the full step trace and the DB diff. */
public record AgentResult(String conversationId, String reply, String replySource, String decision,
                          List<DbChange> dbChanges, List<TraceEvent> trace, Map<String, Object> stats) {
}
