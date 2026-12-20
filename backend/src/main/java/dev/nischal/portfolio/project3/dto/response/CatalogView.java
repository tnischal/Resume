package dev.nischal.portfolio.project3.dto.response;

import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;

import java.util.List;

/** The task dropdown, grouped by BA phase, plus what the AI side can do right now. */
public record CatalogView(List<Phase> phases, Capabilities capabilities) {

    public record Phase(String name, List<TaskDefinition> tasks) {
    }

    /** @param llm false: template drafts only; audio and image inputs are off */
    public record Capabilities(boolean llm, String model, boolean audio, boolean images, boolean semanticSearch) {
    }
}
