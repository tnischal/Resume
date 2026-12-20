package dev.nischal.portfolio.project2.dto.rag;

import java.util.Map;

/** One step of answering a question, shown behind the scenes as it happens. */
public record RagStep(String id, String title, String detail, long ms, Map<String, Object> data) {
}
