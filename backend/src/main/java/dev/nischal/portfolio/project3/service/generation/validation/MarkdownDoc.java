package dev.nischal.portfolio.project3.service.generation.validation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A light read-only view of a Markdown document: its sections, fenced code blocks and tables. */
public final class MarkdownDoc {

    private static final Pattern FENCE = Pattern.compile("```([\\w-]*)[^\\n]*\\n(.*?)```", Pattern.DOTALL);
    private static final Pattern TABLE = Pattern.compile("(?m)^\\s*\\|.*\\|\\s*\\n\\s*\\|?\\s*:?-{3,}");
    private static final Pattern H2 = Pattern.compile("(?m)^##\\s+(.+?)\\s*#*\\s*$");

    /** One fenced block, e.g. {@code ```mermaid}. */
    public record CodeBlock(String language, String body) {
    }

    private final String text;
    private final String prose;

    public MarkdownDoc(String text) {
        this.text = text == null ? "" : text;
        this.prose = FENCE.matcher(this.text).replaceAll("");
    }

    public String text() {
        return text;
    }

    /** The text without fenced code blocks, so a "## heading" inside a code sample is not taken for a section. */
    public String prose() {
        return prose;
    }

    /** Level-2 sections in order: normalised heading to body. */
    public Map<String, String> sections() {
        Map<String, String> out = new LinkedHashMap<>();
        Matcher m = H2.matcher(prose);
        String current = null;
        int start = 0;
        while (m.find()) {
            if (current != null) out.put(current, prose.substring(start, m.start()));
            current = normalise(m.group(1));
            start = m.end();
        }
        if (current != null) out.put(current, prose.substring(start));
        return out;
    }

    public List<CodeBlock> codeBlocks() {
        List<CodeBlock> blocks = new ArrayList<>();
        Matcher m = FENCE.matcher(text);
        while (m.find()) blocks.add(new CodeBlock(m.group(1).toLowerCase(Locale.ROOT), m.group(2)));
        return blocks;
    }

    public boolean hasTable() {
        return TABLE.matcher(prose).find();
    }

    /** "3. Business Requirements (BR)" and "business requirements" both become "business requirements". */
    public static String normalise(String heading) {
        return heading.toLowerCase(Locale.ROOT)
                .replaceAll("^[\\d.\\s]+", "")
                .replaceAll("[*_`]", "")
                .replaceAll("\\(.*?\\)", "")
                .replaceAll("[^\\p{L}\\p{N}/&\\s-]", " ")
                .replaceAll("\\s+", " ")
                .strip();
    }
}
