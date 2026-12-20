package dev.nischal.portfolio.project2.api;

import dev.nischal.portfolio.project2.entity.enums.Language;
import dev.nischal.portfolio.project2.dto.ProtectedPayload;
import dev.nischal.portfolio.project2.service.protection.ProtectedContentService;
import dev.nischal.portfolio.project2.service.reader.ReadingService;
import dev.nischal.portfolio.project2.service.reader.SearchService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Content endpoints used by the pages' JavaScript. Every response is encrypted with the
 * page key identified by the {@code X-Page-Nonce} header.
 */
@RestController
@RequestMapping("/api/p2")
public class ContentController {

    static final String NONCE_HEADER = "X-Page-Nonce";

    private final ReadingService readingService;
    private final SearchService searchService;
    private final ProtectedContentService protectedContentService;

    public ContentController(ReadingService readingService, SearchService searchService,
                                ProtectedContentService protectedContentService) {
        this.readingService = readingService;
        this.searchService = searchService;
        this.protectedContentService = protectedContentService;
    }

    @GetMapping("/chapter")
    public ProtectedPayload chapter(@RequestParam int book,
                                    @RequestParam int chapter,
                                    @RequestParam(name = "langs", defaultValue = "EN,NE,HI") String langs,
                                    @RequestParam(name = "explain", required = false) String explain,
                                    @RequestHeader(NONCE_HEADER) String nonce,
                                    HttpServletRequest request) {
        return protectedContentService.protect(
                readingService.readChapter(book, chapter, Language.parseList(langs), Language.parseOne(explain)),
                request.getSession(false), nonce);
    }

    @GetMapping("/search")
    public ProtectedPayload search(@RequestParam("q") String keyword,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(name = "book", required = false) Integer book,
                                   @RequestHeader(NONCE_HEADER) String nonce,
                                   HttpServletRequest request) {
        return protectedContentService.protect(
                searchService.search(keyword, book, page),
                request.getSession(false), nonce);
    }
}
