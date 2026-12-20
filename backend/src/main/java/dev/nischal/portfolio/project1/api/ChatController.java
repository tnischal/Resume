package dev.nischal.portfolio.project1.api;

import dev.nischal.portfolio.common.util.Text;
import dev.nischal.portfolio.project1.dto.request.ChatRequest;
import dev.nischal.portfolio.project1.dto.response.AgentResult;
import dev.nischal.portfolio.project1.dto.response.ConversationStarted;
import dev.nischal.portfolio.project1.dto.response.StreamError;
import dev.nischal.portfolio.project1.entity.ChatMessage;
import dev.nischal.portfolio.project1.service.agent.SupportAgentService;
import jakarta.annotation.PreDestroy;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Customer chat with the support agent. The streaming endpoint sends every pipeline step as it happens. */
@Slf4j
@RestController
@RequestMapping("/api/p1")
public class ChatController {

    private static final long STREAM_TIMEOUT_MS = 60_000L;

    private final SupportAgentService agent;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ChatController(SupportAgentService agent) {
        this.agent = agent;
    }

    /** Server-Sent Events: {@code meta}, then one {@code step} per pipeline step, then {@code result} (or {@code error}). */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest req) {
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        String conversationId = conversationId(req);
        executor.submit(() -> {
            try {
                send(emitter, "meta", new ConversationStarted(conversationId));
                AgentResult result = agent.handle(conversationId, req.customerId(), req.message(), step -> send(emitter, "step", step));
                send(emitter, "result", result);
            } catch (RuntimeException e) {
                log.warn("chat stream failed: {}", e.toString());
                trySend(emitter, new StreamError(String.valueOf(e.getMessage())));
            } finally {
                emitter.complete();
            }
        });
        return emitter;
    }

    /** Same pipeline without streaming; handy for curl and tests. */
    @PostMapping("/chat")
    public AgentResult chat(@Valid @RequestBody ChatRequest req) {
        return agent.handle(conversationId(req), req.customerId(), req.message(), step -> { });
    }

    @GetMapping("/conversations/{id}/messages")
    public List<ChatMessage> messages(@PathVariable String id) {
        return agent.conversation(id);
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }

    private static void send(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            throw new UncheckedIOException("client disconnected", e);
        }
    }

    private static void trySend(SseEmitter emitter, StreamError error) {
        try {
            send(emitter, "error", error);
        } catch (UncheckedIOException ignored) {
            // client already gone
        }
    }

    private static String conversationId(ChatRequest req) {
        return Text.isBlank(req.conversationId()) ? "conv-" + UUID.randomUUID().toString().substring(0, 8) : req.conversationId();
    }
}
