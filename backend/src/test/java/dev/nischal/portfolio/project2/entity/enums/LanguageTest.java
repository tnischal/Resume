package dev.nischal.portfolio.project2.entity.enums;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageTest {

    @Test
    void parsesAnyCombinationAndIgnoresUnknownCodes() {
        assertEquals(EnumSet.of(Language.EN, Language.HI), Language.parseList("hi, en,xx"));
        assertEquals(EnumSet.of(Language.NE), Language.parseList("NE"));
        assertEquals(EnumSet.of(Language.GU, Language.EN), Language.parseList("gu,en"));
        assertTrue(Language.parseList("").isEmpty());
    }
}
