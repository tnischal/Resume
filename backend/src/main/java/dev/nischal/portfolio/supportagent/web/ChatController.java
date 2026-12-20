package dev.nischal.portfolio.supportagent.web;

import dev.nischal.portfolio.supportagent.agent.AgentResult;
import dev.nischal.portfolio.supportagent.agent.SupportAgent;
import dev.nischal.portfolio.supportagent.domain.ChatMessage;
import dev.nischal.portfolio.supportagent.domain.ChatMessageRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/p1")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    public record ChatRequest(@NotNull Long customerId, String conversationId,
                              @NotBlank @Size(max = 1000) String message) { }

    private final SupportAgent agent;
    private final ChatMessageRepository chat;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ChatController(SupportAgent agent, ChatMessageRepository chat) {
        this.agent = agent;
        this.chat = chat;
    }

    /** Streams each pipeline step to the browser as it happens (Server-Sent Events). */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest req) {
        SseEmitter emitter = new SseEmitter(60_000L);
        String conversationId = conversationId(req);
        executor.submit(() -> {
            try {
                emitter.send(SseEmitter.event().name("meta").data(Map.of("conversationId", conversationId)));
                AgentResult result = agent.handle(conversationId, req.customerId(), req.message(), step -> {
                    try {
                        emitter.send(SseEmitter.event().name("step").data(step, MediaType.APPLICATION_JSON));
                    } catch (IOException e) {
                        throw new IllegalStateException("client disconnected", e);
                    }
                });
                emitter.send(SseEmitter.event().name("result").data(result, MediaType.APPLICATION_JSON));
                emitter.complete();
            } catch (Exception e) {
                log.warn("chat stream failed: {}", e.toString());
                try {
                    emitter.send(SseEmitter.event().name("error").data(Map.of("message", String.valueOf(e.getMessage()))));
                } catch (Exception ignored) {
                    // client already gone
                }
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
        return chat.findByConversationIdOrderByIdAsc(id);
    }

    private static String conversationId(ChatRequest req) {
        return req.conversationId() == null || req.conversationId().isBlank()
                ? "conv-" + UUID.randomUUID().toString().substring(0, 8) : req.conversationId();
    }
}
