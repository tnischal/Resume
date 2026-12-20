package dev.nischal.portfolio.project2.service.rag;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.util.VerseTextCleaner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Turns a verse into the text that is embedded. One chaupai is one chunk: it is the natural unit of the scripture,
 * short enough to embed whole, and it is what an answer cites. The meanings are part of the chunk because the verse
 * is in old poetic language, while questions are asked in everyday English, Hindi or Nepali.
 */
@Component
public class VerseChunker {

    /** Far below the embedding model's input limit, even for Devanagari. */
    private static final int MAX_PART = 1_500;

    public record Chunk(String verseId, String text, String hash) {
    }

    public Chunk toChunk(Chaupai c) {
        StringBuilder text = new StringBuilder();
        append(text, "Book", c.getBookName());
        append(text, "Chapter", c.getPrakaranName());
        append(text, "Verse", VerseTextCleaner.devanagariOnly(c.getChaupai()));
        append(text, "Transliteration", c.getChaupaiInEnglish());
        append(text, "Meaning", c.getEnglishMeaning());
        append(text, "अर्थ", c.getHindiMeaning());
        return new Chunk(c.getId(), text.toString(), sha256(text.toString()));
    }

    private static void append(StringBuilder out, String label, String value) {
        if (value == null || value.isBlank() || "None".equals(value)) return;
        String clean = value.strip();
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
