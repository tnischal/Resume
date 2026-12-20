package dev.nischal.portfolio.project2.api;

import dev.nischal.portfolio.common.web.SseStreamer;
import dev.nischal.portfolio.project2.dto.rag.AskAnswer;
import dev.nischal.portfolio.project2.dto.rag.AskRequest;
import dev.nischal.portfolio.project2.dto.rag.IndexStatus;
import dev.nischal.portfolio.project2.service.rag.AskService;
import dev.nischal.portfolio.project2.service.rag.VerseIndexer;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Questions answered from the scripture (RAG). */
@RestController
@RequestMapping("/api/p2/rag")
public class AskController {

    private final AskService askService;
    private final VerseIndexer indexer;
    private final SseStreamer streamer;

    public AskController(AskService askService, VerseIndexer indexer, SseStreamer streamer) {
        this.askService = askService;
        this.indexer = indexer;
        this.streamer = streamer;
    }

    /** Server-Sent Events: one {@code step} per pipeline step, then {@code result} (or {@code error}). */
    @PostMapping(value = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody AskRequest request) {
        return streamer.stream(sink ->
                sink.send("result", askService.ask(request.question(), step -> sink.send("step", step))));
    }

    @PostMapping("/ask")
    public AskAnswer ask(@Valid @RequestBody AskRequest request) {
        return askService.ask(request.question(), step -> { });
    }

    @GetMapping("/status")
    public IndexStatus status() {
        return indexer.status();
    }
}
