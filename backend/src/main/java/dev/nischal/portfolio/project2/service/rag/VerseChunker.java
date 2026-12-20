package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.util.VerseTextCleaner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Turns a verse into the texts that are embedded. The main chunk is the whole chaupai with its meanings, because the
 * verse is in old poetic language, while questions are asked in everyday English, Hindi or Nepali. The long
 * explanation, which some verses have, gets chunks of its own: mixed into the main chunk it would drown the verse.
 * Every chunk leads back to its verse, which is what an answer cites.
 */
@Component
public class VerseChunker {

    /** Far below the embedding model's input limit, even for Devanagari. */
    static final int MAX_PART = 1_500;
    /** Passages of a long explanation given to the LLM: the one that matched and its neighbours. */
    private static final int EXCERPT_PASSAGES = 3;

    private static final String ENGLISH = "#en";
    private static final String HINDI = "#hi";

    public record Chunk(String id, String text, String hash) {
    }

    public List<Chunk> toChunks(Chaupai c) {
        List<Chunk> chunks = new ArrayList<>();
        chunks.add(mainChunk(c));
        // The main chunk holds only the start of an unusually long meaning.
        if (clean(c.getEnglishMeaning()).length() > MAX_PART) addPassages(chunks, c, "#me", "Meaning", c.getEnglishMeaning());
        if (clean(c.getHindiMeaning()).length() > MAX_PART) addPassages(chunks, c, "#mh", "अर्थ", c.getHindiMeaning());
        addPassages(chunks, c, ENGLISH, "Explanation", c.getEnglishExplanation());
        addPassages(chunks, c, HINDI, "व्याख्या", c.getHindiExplanation());
        return chunks;
    }

    /**
     * The explanation to show the LLM, or null: all of it when it is short, otherwise the passages around the chunk that
     * matched, in the language that matched.
     */
    public String explanationExcerpt(Chaupai c, String matchedChunkId) {
        String suffix = matchedChunkId.substring(c.getId().length());
        boolean matchedHindi = suffix.startsWith(HINDI);
        List<String> passages = split(clean(matchedHindi ? c.getHindiExplanation() : c.getEnglishExplanation()));
        if (passages.isEmpty()) passages = split(clean(c.getHindiExplanation()));
        if (passages.isEmpty()) return null;
        int matched = matchedHindi || suffix.startsWith(ENGLISH) ? Integer.parseInt(suffix.substring(ENGLISH.length())) : 0;
        int from = Math.clamp(matched - 1, 0, Math.max(0, passages.size() - EXCERPT_PASSAGES));
        int to = Math.min(passages.size(), from + EXCERPT_PASSAGES);
        return (from > 0 ? "… " : "") + String.join(" ", passages.subList(from, to)) + (to < passages.size() ? " …" : "");
    }

    private static Chunk mainChunk(Chaupai c) {
        StringBuilder text = new StringBuilder();
        append(text, "Book", c.getBookName());
        append(text, "Chapter", c.getPrakaranName());
        append(text, "Verse", VerseTextCleaner.devanagariOnly(c.getChaupai()));
        append(text, "Transliteration", c.getChaupaiInEnglish());
        append(text, "Meaning", c.getEnglishMeaning());
        append(text, "अर्थ", c.getHindiMeaning());
        return new Chunk(c.getId(), text.toString(), sha256(text.toString()));
    }

    private static void addPassages(List<Chunk> chunks, Chaupai c, String suffix, String label, String value) {
        List<String> passages = split(clean(value));
        for (int i = 0; i < passages.size(); i++) {
            StringBuilder text = new StringBuilder();
            append(text, "Book", c.getBookName());
            append(text, "Chapter", c.getPrakaranName());
            append(text, label, passages.get(i));
            chunks.add(new Chunk(c.getId() + suffix + i, text.toString(), sha256(text.toString())));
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

    private static String clean(String value) {
        return value == null || "None".equals(value) ? "" : value.strip();
    }

    private static void append(StringBuilder out, String label, String value) {
        String clean = clean(value);
        if (clean.isEmpty()) return;
        out.append(label).append(": ").append(clean, 0, Math.min(clean.length(), MAX_PART)).append('\n');
    }

    private static String sha256(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
