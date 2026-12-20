package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.project3.service.knowledge.Passage;

import java.util.List;
import java.util.Map;

/**
 * Everything the task is built from, as one text for the prompt, plus a record of what went in and why.
 *
 * @param text          the prompt context (sensitive data masked)
 * @param upstream      full text of the selected earlier artifacts, for the traceability check
 * @param included      sources sent in full
 * @param retrieved     passages retrieved by relevance (company documents, and sources too large to send in full)
 * @param maskedItems   card or ID numbers masked before the text left the server
 */
public record AssembledContext(String text, String upstream, List<Map<String, Object>> included, List<Passage> retrieved,
                               String retrievalMethod, int maskedItems, List<Long> sourceArtifactIds) {
}
