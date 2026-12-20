package dev.nischal.portfolio.project3.service.generation.step;

import dev.nischal.portfolio.project3.service.generation.validation.MarkdownDoc;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Human in the loop, after drafting: reads the "Open Questions" section so each question can be answered in the UI and
 * fed into the next version.
 */
@Component
public class OpenQuestionExtractor {

    private static final Pattern ITEM = Pattern.compile("^\\s*(?:[-*+]|\\d+[.)])\\s+(.+)$");
    private static final int MAX = 15;

    public List<String> extract(String markdown) {
        Map<String, String> sections = new MarkdownDoc(markdown).sections();
        String body = sections.getOrDefault("open questions", "");
        return body.lines()
                .map(l -> ITEM.matcher(l))
                .filter(m -> m.matches())
                .map(m -> m.group(1).replaceAll("\\*\\*", "").strip())
                .filter(q -> q.length() > 3 && !q.toLowerCase().matches("none\\.?|n/a\\.?|no open questions\\.?"))
                .limit(MAX)
                .toList();
    }
}
