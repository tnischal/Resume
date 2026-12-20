package dev.nischal.portfolio.project2.util;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegexEscaperTest {

    @Test
    void metacharactersAreMatchedLiterally() {
        String escaped = RegexEscaper.escape("a.*(b)");
        assertEquals("a\\.\\*\\(b\\)", escaped);
        assertTrue(Pattern.compile(escaped).matcher("xx a.*(b) yy").find());
        assertFalse(Pattern.compile(escaped).matcher("aXXb").find());
    }

    @Test
    void devanagariIsUnchanged() {
        assertEquals("राज जी", RegexEscaper.escape("राज जी"));
    }
}
