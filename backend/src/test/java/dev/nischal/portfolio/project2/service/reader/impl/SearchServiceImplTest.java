package dev.nischal.portfolio.project2.service.reader.impl;

import dev.nischal.portfolio.project2.service.reader.CatalogService;

import dev.nischal.portfolio.project2.config.ReaderProperties;
import dev.nischal.portfolio.project2.entity.Chaupai;
import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.SearchResultDto;
import dev.nischal.portfolio.project2.service.reader.ChaupaiMapper;
import dev.nischal.portfolio.project2.repo.ChaupaiReadRepository;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SearchServiceImplTest {

    private final ChaupaiReadRepository repository = mock(ChaupaiReadRepository.class);
    private final CatalogService catalog = mock(CatalogService.class);
    private final SearchServiceImpl service =
            new SearchServiceImpl(repository, new ChaupaiMapper(), catalog, new ReaderProperties());

    private Chaupai verse() {
        Chaupai c = new Chaupai();
        c.setSearchId(20001001);
        c.setChaupai("सब ढूंढे ॥");
        c.setChaupaiInEnglish("Sab dhundhe");
        c.setChaupaiInGujarati("સબ ઢૂંઢે ॥");
        c.setBookName("ब्रज रास बाका");
        c.setPrakaranId(1);
        c.setChaupaiId(1);
        return c;
    }

    private void givenCounts() {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        counts.put(1, 30L);
        counts.put(20, 21L);
        when(repository.countMatchesByBook("राज")).thenReturn(counts);
        when(catalog.listBooks()).thenReturn(List.of(
                new BookDto(1, "रास"), new BookDto(5, "कलस"), new BookDto(20, "ब्रज रास बाका")));
    }

    @Test
    void returnsMappedHitsAndPerBookCounts() {
        givenCounts();
        when(repository.searchVerses("राज", null, 50, 50)).thenReturn(List.of(verse()));

        SearchResultDto result = service.search("  राज ", null, 1);

        assertEquals(51, result.totalItems());
        assertEquals(51, result.allItems());
        assertNull(result.book());
        assertEquals(2, result.books().size());
        assertEquals(20, result.books().get(1).bookId());
        assertEquals("सब ढूंढे ॥", result.items().get(0).verse());
        assertEquals("Sab dhundhe", result.items().get(0).verseEnglish());
        assertEquals("સબ ઢૂંઢે ॥", result.items().get(0).verseGujarati());
        verify(repository).searchVerses("राज", null, 50, 50);
    }

    @Test
    void filtersToOneBook() {
        givenCounts();
        when(repository.searchVerses("राज", 20, 0, 50)).thenReturn(List.of(verse()));

        SearchResultDto result = service.search("राज", 20, 0);

        assertEquals(20, result.book());
        assertEquals(21, result.totalItems());
        assertEquals(51, result.allItems());
    }

    @Test
    void ignoresBookWithoutMatches() {
        givenCounts();
        SearchResultDto result = service.search("राज", 5, 0);
        assertNull(result.book());
        verify(repository).searchVerses("राज", null, 0, 50);
    }

    @Test
    void rejectsTooShortKeyword() {
        assertThrows(IllegalArgumentException.class, () -> service.search("a", null, 0));
    }
}
