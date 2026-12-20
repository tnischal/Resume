package dev.nischal.portfolio.project3.service.catalog;

import dev.nischal.portfolio.common.llm.EmbeddingClient;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.common.llm.SpeechToTextClient;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.response.CatalogView;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The task dropdown grouped by phase, with what the AI side can do on this server. */
@Service
public class TaskCatalogViewService {

    private final TaskCatalog catalog;
    private final LlmClient llm;
    private final SpeechToTextClient speech;
    private final EmbeddingClient embeddings;

    public TaskCatalogViewService(TaskCatalog catalog, LlmClient llm, SpeechToTextClient speech, EmbeddingClient embeddings) {
        this.catalog = catalog;
        this.llm = llm;
        this.speech = speech;
        this.embeddings = embeddings;
    }

    public CatalogView view() {
        Map<String, List<TaskDefinition>> byPhase = new LinkedHashMap<>();
        for (TaskDefinition t : catalog.all()) byPhase.computeIfAbsent(t.phase(), k -> new ArrayList<>()).add(t);
        List<CatalogView.Phase> phases = byPhase.entrySet().stream().map(e -> new CatalogView.Phase(e.getKey(), e.getValue())).toList();
        boolean on = llm.available();
        return new CatalogView(phases, new CatalogView.Capabilities(on, llm.model(), speech.available(), on, embeddings.available()));
    }
}
