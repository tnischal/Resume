package dev.nischal.portfolio.project2.service.reader;

import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.entity.enums.Language;
import dev.nischal.portfolio.project2.dto.SearchHitDto;
import dev.nischal.portfolio.project2.dto.rag.SourceVerse;
import dev.nischal.portfolio.project2.dto.VerseDto;
import dev.nischal.portfolio.project2.util.VerseTextCleaner;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Converts documents into view DTOs (Single Responsibility: mapping only).
 */
@Component
public class ChaupaiMapper {

    /**
     * @param languages    meanings to include
     * @param explanation  the one language whose explanation is included, or {@code null} for none
     */
    public VerseDto toVerse(Chaupai c, Set<Language> languages, Language explanation) {
        return new VerseDto(
                nz(c.getSearchId()),
                nz(c.getChaupaiId()),
                VerseTextCleaner.devanagariOnly(c.getChaupai()),
                blankToNull(c.getChaupaiInEnglish()),
                blankToNull(c.getChaupaiInGujarati()),
                languages.contains(Language.EN) ? blankToNull(c.getEnglishMeaning()) : null,
                languages.contains(Language.NE) ? blankToNull(c.getNepaliMeaning()) : null,
                languages.contains(Language.HI) ? blankToNull(c.getHindiMeaning()) : null,
                languages.contains(Language.GU) ? blankToNull(c.getGujaratiMeaning()) : null,
                explanation == Language.EN ? blankToNull(c.getEnglishExplanation()) : null,
                explanation == Language.NE ? blankToNull(c.getNepaliExplanation()) : null,
                explanation == Language.HI ? blankToNull(c.getHindiExplanation()) : null,
                explanation == Language.GU ? blankToNull(c.getGujaratiExplanation()) : null);
    }

    public SearchHitDto toSearchHit(Chaupai c) {
        return new SearchHitDto(
                nz(c.getSearchId()),
                VerseTextCleaner.devanagariOnly(c.getChaupai()),
                blankToNull(c.getChaupaiInEnglish()),
                blankToNull(c.getChaupaiInGujarati()),
                c.getBookName(),
                nz(c.getPrakaranId()),
                nz(c.getChaupaiId()));
    }

    /** A verse retrieved for a question, with the number the answer cites it by. */
    public SourceVerse toSource(Chaupai c, int number, double score, String explanation) {
        return new SourceVerse(number, score,
                nz(c.getBookId()), c.getBookName(),
                nz(c.getPrakaranId()), blankToNull(c.getPrakaranName()),
                nz(c.getChaupaiId()),
                // Line breaks are stored as a literal \n; a source is shown on one line.
                VerseTextCleaner.devanagariOnly(c.getChaupai()).replace("\\n", " "),
                blankToNull(c.getChaupaiInEnglish()),
                blankToNull(c.getEnglishMeaning()),
                blankToNull(c.getHindiMeaning()),
                blankToNull(c.getNepaliMeaning()),
                explanation);
    }

    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() || "None".equals(value) ? null : value.strip();
    }
}
