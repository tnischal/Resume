package dev.nischal.portfolio.common.web;

import dev.nischal.portfolio.common.exception.BusinessRuleException;
import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Runs work in the background and streams its progress to the browser as Server-Sent Events. */
@Slf4j
@Component
public class SseStreamer {

    private static final long STREAM_TIMEOUT_MS = 60_000L;

    /** Sends one named event with a JSON body. */
    @FunctionalInterface
    public interface EventSink {
        void send(String event, Object data);
    }

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    /** A failure is sent as an {@code error} event: {@code {"message": "..."}}. */
    public SseEmitter stream(Consumer<EventSink> work) {
        return stream(STREAM_TIMEOUT_MS, work);
    }

    /** Same as {@link #stream(Consumer)}, for work that may run longer than a minute (several LLM calls). */
    public SseEmitter stream(long timeoutMs, Consumer<EventSink> work) {
        SseEmitter emitter = new SseEmitter(timeoutMs);
        EventSink sink = (event, data) -> send(emitter, event, data);
        executor.submit(() -> {
            try {
                work.accept(sink);
            } catch (RuntimeException e) {
                log.warn("stream failed: {}", e.toString());
                trySend(emitter, userMessage(e));
            } finally {
                emitter.complete();
            }
        });
        return emitter;
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }

    /** Only messages written for people are shown; anything else could leak internals. */
    private static String userMessage(RuntimeException e) {
        return e instanceof IllegalArgumentException || e instanceof NotFoundException
                || e instanceof BusinessRuleException || e instanceof ServiceUnavailableException
                ? String.valueOf(e.getMessage()) : "Something went wrong. Please try again.";
    }

    private static void send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            throw new UncheckedIOException("client disconnected", e);
        }
    }

    private static void trySend(SseEmitter emitter, String message) {
        try {
            send(emitter, "error", Map.of("message", message));
        } catch (UncheckedIOException | IllegalStateException ignored) {
            // client already gone
        }
    }
}
