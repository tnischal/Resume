package dev.nischal.portfolio.supportagent.trace;

import java.util.Map;

/** A row-level change recorded by the service layer, shown as the "DB diff" in the playground. */
public record DbChange(String table, String op, Object id, Map<String, Object> before, Map<String, Object> after) {
}
