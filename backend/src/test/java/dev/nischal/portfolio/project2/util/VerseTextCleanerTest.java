package dev.nischal.portfolio.project2.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VerseTextCleanerTest {

    @Test
    void removesTrailingTransliteration() {
        assertEquals("सब ढूंढे सबे म्याराजको ॥",
                VerseTextCleaner.devanagariOnly("सब ढूंढे सबे म्याराजको ॥ Sab dhundhe sabe myarajko."));
    }

    @Test
    void keepsPureDevanagari() {
        assertEquals("एह बानी बीतक राजकी ॥", VerseTextCleaner.devanagariOnly("एह बानी बीतक राजकी ॥"));
    }
}
