package dev.nischal.portfolio.project1.dto.response;

import java.util.List;

/** A scripted demo conversation shown as a chip in the playground. */
public record Scenario(String key, String title, String persona, List<String> messages, String expect, String category) {
}
