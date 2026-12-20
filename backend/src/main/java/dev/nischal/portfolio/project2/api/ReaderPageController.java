package dev.nischal.portfolio.project2.api;

import dev.nischal.portfolio.project2.api.guard.ReaderPaths;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** The reader is its own small React app (frontend/reader.html); a refresh or shared link must return its page. */
@Controller
public class ReaderPageController {

    @GetMapping({ReaderPaths.PAGES, ReaderPaths.PAGES + "/**"})
    public String reader() {
        return "forward:/reader.html";
    }
}
