package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.entity.enums.Language;
import dev.nischal.portfolio.project2.dto.VerseDto;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChaupaiMapperTest {

    private final ChaupaiMapper mapper = new ChaupaiMapper();

    private Chaupai verse() {
        Chaupai c = new Chaupai();
        c.setSearchId(1);
        c.setChaupaiId(1);
        c.setChaupai("सब ढूंढे ॥");
        c.setEnglishMeaning("All search");
        c.setNepaliMeaning("सबै खोज्छन्");
        c.setEnglishExplanation("A longer English explanation.");
        c.setNepaliExplanation("लामो नेपाली व्याख्या।");
        c.setHindiExplanation("None");
        return c;
    }

    @Test
    void sendsOnlyTheOneExplanationAskedFor() {
        VerseDto v = mapper.toVerse(verse(), EnumSet.of(Language.EN, Language.NE), Language.NE);
        assertEquals("All search", v.english());
        assertEquals("सबै खोज्छन्", v.nepali());
        assertEquals("लामो नेपाली व्याख्या।", v.nepaliExplanation());
        assertNull(v.englishExplanation());   // English meaning is shown, but its explanation was not asked for
    }

    @Test
    void explanationLanguageIsIndependentOfTheMeanings() {
        VerseDto v = mapper.toVerse(verse(), EnumSet.noneOf(Language.class), Language.EN);
        assertNull(v.english());
        assertEquals("A longer English explanation.", v.englishExplanation());
        assertNull(mapper.toVerse(verse(), EnumSet.of(Language.HI), Language.HI).hindiExplanation()); // "None" = empty
    }

    @Test
    void noExplanationWhenOff() {
        VerseDto v = mapper.toVerse(verse(), EnumSet.of(Language.EN, Language.NE), null);
        assertNull(v.englishExplanation());
        assertNull(v.nepaliExplanation());
    }

    @Test
    void parsesOneExplanationLanguage() {
        assertEquals(Language.HI, Language.parseOne("hi"));
        assertNull(Language.parseOne("off"));
        assertNull(Language.parseOne(null));
        assertNull(Language.parseOne("EN,HI"));
    }
}
