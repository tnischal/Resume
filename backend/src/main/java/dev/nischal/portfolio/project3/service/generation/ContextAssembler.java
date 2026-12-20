package dev.nischal.portfolio.project3.service.generation;

import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dao.ArtifactDao;
import dev.nischal.portfolio.project3.dao.InitiativeDao;
import dev.nischal.portfolio.project3.dto.catalog.TaskDefinition;
import dev.nischal.portfolio.project3.dto.catalog.TaskField;
import dev.nischal.portfolio.project3.dto.request.RunRequest;
import dev.nischal.portfolio.project3.entity.Artifact;
import dev.nischal.portfolio.project3.entity.Clarification;
import dev.nischal.portfolio.project3.entity.Initiative;
import dev.nischal.portfolio.project3.entity.InputItem;
import dev.nischal.portfolio.project3.entity.enums.ChunkSource;
import dev.nischal.portfolio.project3.entity.enums.ClarificationStatus;
import dev.nischal.portfolio.project3.entity.enums.InputKind;
import dev.nischal.portfolio.project3.service.knowledge.KnowledgeIndex;
import dev.nischal.portfolio.project3.service.knowledge.Passage;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Builds the task's context from the initiative's memory, within a size budget:
 * <ol>
 *   <li>always in full: the task's fields, the BA's answers and one-off instructions;</li>
 *   <li>in full while they fit: the selected earlier artifacts, then the selected inputs;</li>
 *   <li>retrieved by relevance: company documents, and the parts of selected sources that did not fit.</li>
 * </ol>
 * Card and ID numbers are masked before the text leaves the server.
 */
@Component
public class ContextAssembler {

    private final InitiativeDao initiatives;
    private final ArtifactDao artifacts;
    private final KnowledgeIndex index;
    private final BaCopilotProperties props;

    public ContextAssembler(InitiativeDao initiatives, ArtifactDao artifacts, KnowledgeIndex index, BaCopilotProperties props) {
        this.initiatives = initiatives;
        this.artifacts = artifacts;
        this.index = index;
        this.props = props;
    }

    public AssembledContext assemble(WorkspaceId ws, Initiative initiative, TaskDefinition task, RunRequest request,
                                     RoleContext role) {
        StringBuilder sb = new StringBuilder();
        List<Map<String, Object>> included = new ArrayList<>();
        sb.append("=== INITIATIVE ===\n").append(initiative.getName());
        if (initiative.getDescription() != null && !initiative.getDescription().isBlank()) sb.append("\n").append(initiative.getDescription());

        StringBuilder fields = new StringBuilder();
        for (TaskField f : task.fields()) {
            String v = request.fields().get(f.key());
            if (v != null && !v.isBlank()) fields.append("- ").append(f.label()).append(": ").append(v.strip()).append('\n');
        }
        if (!fields.isEmpty()) sb.append("\n\n=== TASK INPUTS ===\n").append(fields);
        String earlier = earlierFields(initiative, task);
        if (!earlier.isEmpty()) sb.append("\n\n=== WHAT THE BA SAID IN EARLIER TASKS ===\n").append(earlier);
        if (!request.instructions().isBlank()) sb.append("\n\n=== EXTRA INSTRUCTIONS FROM THE BA ===\n").append(request.instructions());

        if (request.includeAnswers()) {
            List<Clarification> answered = initiatives.clarifications(initiative.getId()).stream()
                    .filter(c -> c.getStatus() == ClarificationStatus.ANSWERED).toList();
            if (!answered.isEmpty()) {
                sb.append("\n\n=== ANSWERS FROM THE BA (authoritative) ===\n");
                answered.forEach(c -> sb.append("Q: ").append(c.getQuestion()).append("\nA: ").append(c.getAnswer()).append("\n"));
                included.add(Map.of("type", "answers", "count", answered.size()));
            }
        }

        int budget = props.maxContextChars() - sb.length();
        Set<String> fullSources = new HashSet<>();
        Set<String> selectedSources = new HashSet<>();

        List<Artifact> selectedArtifacts = artifacts.byInitiative(initiative.getId()).stream()
                .filter(a -> request.artifactIds().contains(a.getId()) && !a.getId().equals(request.regenerateArtifactId()))
                .toList();
        StringBuilder upstream = new StringBuilder();
        StringBuilder artifactText = new StringBuilder();
        for (Artifact a : selectedArtifacts) {
            upstream.append(a.getContent()).append("\n\n");
            selectedSources.add("A" + a.getId());
            String block = "\n--- [A" + a.getId() + "] " + a.getTitle() + " v" + a.getVersion() + " (" + a.getStatus() + ") ---\n" + a.getContent() + "\n";
            boolean fits = block.length() <= budget;
            if (fits) {
                artifactText.append(block);
                budget -= block.length();
                fullSources.add("A" + a.getId());
            }
            included.add(item("artifact", "A" + a.getId(), a.getTitle() + " v" + a.getVersion(), a.getContent().length(), fits));
        }
        if (!artifactText.isEmpty()) sb.append("\n\n=== EARLIER ARTIFACTS OF THIS INITIATIVE ===").append(artifactText);

        StringBuilder inputText = new StringBuilder();
        for (InputItem i : initiatives.inputs(initiative.getId())) {
            if (!request.inputIds().contains(i.getId())) continue;
            selectedSources.add("I" + i.getId());
            String block = "\n--- [I" + i.getId() + "] " + i.getLabel() + " (" + i.getKind() + ") ---\n" + i.getContent() + "\n";
            boolean fits = block.length() <= budget;
            if (fits) {
                inputText.append(block);
                budget -= block.length();
                fullSources.add("I" + i.getId());
            }
            included.add(item("input", "I" + i.getId(), i.getLabel(), i.getContent().length(), fits));
        }
        if (!inputText.isEmpty()) sb.append("\n\n=== INPUTS AND EVIDENCE ===").append(inputText);

        Set<Long> guardrailIds = new HashSet<>(role.guardrailDocIds());
        KnowledgeIndex.SearchResult search = index.search(ws, initiative.getId(), query(task, request, initiative), props.retrievalTopK(),
                p -> p.source() == ChunkSource.DOCUMENT ? !guardrailIds.contains(p.sourceId())
                        : selectedSources.contains(p.tag()) && !fullSources.contains(p.tag()));
        if (!search.passages().isEmpty()) {
            sb.append("\n\n=== COMPANY KNOWLEDGE AND RETRIEVED PASSAGES (cite the tag) ===\n");
            for (Passage p : search.passages()) {
                sb.append("\n[").append(p.tag()).append("] ").append(p.title()).append(":\n").append(p.text()).append("\n");
            }
        }

        SensitiveData.Masked masked = SensitiveData.mask(sb.toString());
        return new AssembledContext(masked.text(), upstream.toString(), included, search.passages(), search.method(),
                masked.total(), selectedArtifacts.stream().map(Artifact::getId).toList());
    }

    /** Latest value of each field given in earlier tasks of this initiative that this task does not ask for itself. */
    private String earlierFields(Initiative initiative, TaskDefinition task) {
        Map<String, InputItem> latest = new LinkedHashMap<>();
        initiatives.inputs(initiative.getId()).stream()
                .filter(i -> i.getKind() == InputKind.FIELD && i.getFieldKey() != null && task.field(i.getFieldKey()).isEmpty())
                .forEach(i -> latest.put(i.getFieldKey(), i));
        StringBuilder sb = new StringBuilder();
        latest.values().forEach(i -> sb.append("- ").append(i.getLabel()).append(": ").append(i.getContent()).append('\n'));
        return sb.toString();
    }

    private static String query(TaskDefinition task, RunRequest request, Initiative initiative) {
        StringBuilder q = new StringBuilder(task.name()).append(". ").append(task.summary()).append(' ').append(initiative.getName());
        request.fields().values().forEach(v -> q.append(' ').append(v));
        task.mustKnow().forEach(m -> q.append(' ').append(m));
        return q.length() > 3000 ? q.substring(0, 3000) : q.toString();
    }

    private static Map<String, Object> item(String type, String tag, String title, int chars, boolean full) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("tag", tag);
        m.put("title", title);
        m.put("chars", chars);
        m.put("sent", full ? "in full" : "too large: relevant passages retrieved instead");
        return m;
    }
}
