package dev.nischal.portfolio.project3.service.knowledge;

import dev.nischal.portfolio.project3.entity.enums.ChunkSource;

/** A retrieved passage with where it came from and how well it matched (0..1). */
public record Passage(ChunkSource source, Long sourceId, String title, String text, double score) {

    /** A short citation tag such as {@code D3} (document 3), {@code I7} (input 7) or {@code A2} (artifact 2). */
    public String tag() {
        return switch (source) {
            case DOCUMENT -> "D";
            case INPUT -> "I";
            case ARTIFACT -> "A";
        } + sourceId;
    }
}
