package dev.nischal.portfolio.project3.service.knowledge;

import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits text into passages of about {@code chunkChars}, on paragraph boundaries where possible, so each retrieved
 * passage reads on its own. A paragraph longer than a chunk is cut on sentence ends.
 */
@Component
public class TextChunker {

    private final int size;

    public TextChunker(BaCopilotProperties props) {
        this.size = props.chunkChars();
    }

    public List<String> split(String text) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) return chunks;
        StringBuilder current = new StringBuilder();
        for (String para : text.split("\\n\\s*\\n")) {
            for (String piece : pieces(para.strip())) {
                if (current.length() > 0 && current.length() + piece.length() + 2 > size) {
                    chunks.add(current.toString());
                    current.setLength(0);
                }
                if (current.length() > 0) current.append("\n\n");
                current.append(piece);
            }
        }
        if (current.length() > 0) chunks.add(current.toString());
        return chunks;
    }

    private List<String> pieces(String para) {
        if (para.length() <= size) return para.isEmpty() ? List.of() : List.of(para);
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (String sentence : para.split("(?<=[.!?])\\s+")) {
            if (sb.length() > 0 && sb.length() + sentence.length() + 1 > size) {
                out.add(sb.toString());
                sb.setLength(0);
            }
            if (sentence.length() > size) {
                for (int i = 0; i < sentence.length(); i += size) out.add(sentence.substring(i, Math.min(sentence.length(), i + size)));
                continue;
            }
            if (sb.length() > 0) sb.append(' ');
            sb.append(sentence);
        }
        if (sb.length() > 0) out.add(sb.toString());
        return out;
    }
}
