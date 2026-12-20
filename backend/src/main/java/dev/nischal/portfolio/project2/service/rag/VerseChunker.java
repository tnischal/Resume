package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.util.VerseTextCleaner;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns a verse into the texts that are embedded. The chaupai, each meaning and each passage of its explanation are
 * embedded on their own, so one vector stands for one kind of text and a short verse is not drowned by a long
 * commentary. Every chunk id starts with the verse id, so a match leads back to the verse, which is what an answer
 * cites.
 */
@Component
public class VerseChunker {

    /** Far below the embedding model's input limit, even for Devanagari. */
    static final int MAX_PART = 1_500;
    /** Passages of a long explanation given to the LLM: the one that matched and its neighbours. */
    private static final int EXCERPT_PASSAGES = 3;

    /** The parts of a verse that get their own vectors. The code is the chunk id suffix: {@code <verseId>#<code><n>}. */
    public enum Part {
        VERSE("v", "verse"),
        ENGLISH_MEANING("me", "English meaning"),
        HINDI_MEANING("mh", "Hindi meaning"),
        ENGLISH_EXPLANATION("ee", "English explanation"),
        HINDI_EXPLANATION("eh", "Hindi explanation");

        private final String code;
        private final String label;

        Part(String code, String label) {
            this.code = code;
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /** @param hash 64-bit fingerprint of the text */
    public record Chunk(String id, Part part, String text, long hash) {
    }

    public List<Chunk> toChunks(Chaupai c) {
        List<Chunk> chunks = new ArrayList<>();
        String verse = joinLines(VerseTextCleaner.devanagariOnly(c.getChaupai()), clean(c.getChaupaiInEnglish()));
        add(chunks, c, Part.VERSE, List.of(verse));
        add(chunks, c, Part.ENGLISH_MEANING, split(clean(c.getEnglishMeaning())));
        add(chunks, c, Part.HINDI_MEANING, split(clean(c.getHindiMeaning())));
        add(chunks, c, Part.ENGLISH_EXPLANATION, split(clean(c.getEnglishExplanation())));
        add(chunks, c, Part.HINDI_EXPLANATION, split(clean(c.getHindiExplanation())));
        return chunks;
    }

    /** Which part of a verse a chunk id stands for. */
    public static Part partOf(String chunkId) {
        int hash = chunkId.indexOf('#');
        if (hash >= 0) {
            String suffix = chunkId.substring(hash + 1);
            for (Part part : Part.values()) {
                if (suffix.startsWith(part.code)) return part;
            }
        }
        return Part.VERSE;
    }

    /**
     * The explanation to show the LLM, or null: all of it when it is short, otherwise the passages around the chunk that
     * matched, in the language that matched.
     */
    public String explanationExcerpt(Chaupai c, String matchedChunkId) {
        Part part = partOf(matchedChunkId);
        boolean hindi = part == Part.HINDI_EXPLANATION;
        List<String> passages = split(clean(hindi ? c.getHindiExplanation() : c.getEnglishExplanation()));
        if (passages.isEmpty()) passages = split(clean(c.getHindiExplanation()));
        if (passages.isEmpty()) return null;
        int matched = hindi || part == Part.ENGLISH_EXPLANATION ? passageNumber(matchedChunkId) : 0;
        int from = Math.clamp(matched - 1, 0, Math.max(0, passages.size() - EXCERPT_PASSAGES));
        int to = Math.min(passages.size(), from + EXCERPT_PASSAGES);
        return (from > 0 ? "… " : "") + String.join(" ", passages.subList(from, to)) + (to < passages.size() ? " …" : "");
    }

    private static int passageNumber(String chunkId) {
        String digits = chunkId.substring(chunkId.indexOf('#') + 3);
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    private static void add(List<Chunk> chunks, Chaupai c, Part part, List<String> passages) {
        for (int i = 0; i < passages.size(); i++) {
            String text = passages.get(i);
            if (text.isBlank()) continue;
            String id = c.getId() + "#" + part.code + (part == Part.VERSE ? "" : i);
            chunks.add(new Chunk(id, part, text, fingerprint(text)));
        }
    }

    /** Cuts a text into passages of at most {@link #MAX_PART} characters, at the end of a sentence where possible. */
    private static List<String> split(String text) {
        List<String> passages = new ArrayList<>();
        int start = 0;
        while (text.length() - start > MAX_PART) {
            int cut = cutPoint(text, start, start + MAX_PART);
            passages.add(text.substring(start, cut).strip());
            start = cut;
        }
        String rest = text.substring(start).strip();
        if (!rest.isEmpty()) passages.add(rest);
        return passages;
    }

    /** Just after the last sentence end in the second half of the window, else the last space, else the hard limit. */
    private static int cutPoint(String text, int start, int limit) {
        int space = -1;
        for (int i = limit - 1; i > start + MAX_PART / 2; i--) {
            if (!Character.isWhitespace(text.charAt(i))) continue;
            if (".?!।॥".indexOf(text.charAt(i - 1)) >= 0) return i;
            if (space < 0) space = i;
        }
        return space < 0 ? limit : space;
    }

    /** Line breaks are stored as a literal \n in some verses. */
    private static String clean(String value) {
        return value == null || "None".equals(value) ? "" : value.replace("\\n", "\n").strip();
    }

    private static String joinLines(String first, String second) {
        String a = clean(first);
        return second.isEmpty() ? a : a.isEmpty() ? second : a + "\n" + second;
    }

    /** The first 64 bits of the SHA-256 of a text: a collision among 100,000 chunks is practically impossible. */
    public static long fingerprint(String text) {
        try {
            return ByteBuffer.wrap(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))).getLong();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
