package dev.nischal.portfolio.project3.api;

import dev.nischal.portfolio.common.web.SseStreamer;
import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.request.AnswersRequest;
import dev.nischal.portfolio.project3.dto.request.RunRequest;
import dev.nischal.portfolio.project3.dto.response.InputDto;
import dev.nischal.portfolio.project3.service.generation.GenerationService;
import dev.nischal.portfolio.project3.service.media.MediaService;
import dev.nischal.portfolio.project3.service.research.StandardsResearchService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Everything that calls the AI model. Kept under {@code /api/p3/ai} so one per-visitor rate limit covers it all.
 * Long-running work streams its steps as Server-Sent Events and ends with a {@code result} event.
 */
@RestController
@RequestMapping("/api/p3/ai")
public class AiController {

    private final GenerationService generation;
    private final StandardsResearchService research;
    private final MediaService media;
    private final SseStreamer streamer;
    private final long streamTimeoutMs;

    public AiController(GenerationService generation, StandardsResearchService research, MediaService media,
                        SseStreamer streamer, BaCopilotProperties props) {
        this.generation = generation;
        this.research = research;
        this.media = media;
        this.streamer = streamer;
        this.streamTimeoutMs = props.streamTimeoutSeconds() * 1000L;
    }

    @PostMapping(value = "/initiatives/{id}/runs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generate(WorkspaceId ws, @PathVariable Long id, @Valid @RequestBody RunRequest request) {
        return streamer.stream(streamTimeoutMs, sink -> sink.send("result", generation.start(ws, id, request, sink)));
    }

    @PostMapping(value = "/runs/{runId}/answers", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter answer(WorkspaceId ws, @PathVariable Long runId, @RequestBody AnswersRequest request) {
        return streamer.stream(streamTimeoutMs, sink -> sink.send("result", generation.resume(ws, runId, request, sink)));
    }

    @PostMapping(value = "/research", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter research(WorkspaceId ws) {
        return streamer.stream(streamTimeoutMs, sink -> sink.send("result", research.research(ws, sink)));
    }

    @PostMapping(value = "/initiatives/{id}/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public InputDto audio(WorkspaceId ws, @PathVariable Long id, @RequestParam("file") MultipartFile file,
                          @RequestParam(required = false) String label, @RequestParam(required = false) String taskKey) {
        return media.transcribe(ws, id, bytes(file), file.getOriginalFilename(), label, taskKey);
    }

    @PostMapping(value = "/initiatives/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public InputDto image(WorkspaceId ws, @PathVariable Long id, @RequestParam("file") MultipartFile file,
                          @RequestParam(required = false) String label, @RequestParam(required = false) String hint,
                          @RequestParam(required = false) String taskKey) {
        return media.readImage(ws, id, bytes(file), file.getContentType(), label, hint, taskKey);
    }

    private static byte[] bytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the upload", e);
        }
    }
}
