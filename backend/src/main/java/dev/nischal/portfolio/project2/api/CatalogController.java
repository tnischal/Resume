package dev.nischal.portfolio.project2.api;

import dev.nischal.portfolio.project2.dto.BookDto;
import dev.nischal.portfolio.project2.dto.ChapterDto;
import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project2.service.reader.CatalogService;
import dev.nischal.portfolio.project2.service.reader.MeaningAvailability;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Book and chapter names for the reader's navigation. These carry no verse text, so they are sent as plain JSON. */
@RestController
@RequestMapping("/api/p2")
public class CatalogController {

    private final CatalogService catalogService;
    private final MeaningAvailability meaningAvailability;

    public CatalogController(CatalogService catalogService, MeaningAvailability meaningAvailability) {
        this.catalogService = catalogService;
        this.meaningAvailability = meaningAvailability;
    }

    /** Meaning languages that have data, e.g. ["EN","NE","HI"]. The reader only offers these. */
    @GetMapping("/meanings")
    public List<String> meanings() {
        return meaningAvailability.available();
    }

    /** Languages that have explanations, e.g. ["NE","HI"]. The reader shows the Explanation switch only when this is not empty. */
    @GetMapping("/explanations")
    public List<String> explanations() {
        return meaningAvailability.explained();
    }

    @GetMapping("/books")
    public List<BookDto> books() {
        return catalogService.listBooks();
    }

    @GetMapping("/books/{bookId}/chapters")
    public List<ChapterDto> chapters(@PathVariable int bookId) {
        if (catalogService.findBook(bookId).isEmpty()) {
            throw new NotFoundException("Book", bookId);
        }
        return catalogService.listChapters(bookId);
    }
}
