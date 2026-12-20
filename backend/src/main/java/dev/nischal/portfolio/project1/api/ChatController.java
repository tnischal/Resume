package dev.nischal.portfolio.project1.api;

import dev.nischal.portfolio.common.util.Text;
import dev.nischal.portfolio.common.web.SseStreamer;
import dev.nischal.portfolio.project1.dto.request.ChatRequest;
import dev.nischal.portfolio.project1.dto.response.AgentResult;
import dev.nischal.portfolio.project1.dto.response.ConversationStarted;
import dev.nischal.portfolio.project1.entity.ChatMessage;
import dev.nischal.portfolio.project1.service.agent.SupportAgentService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

/** Customer chat with the support agent. The streaming endpoint sends every pipeline step as it happens. */
@RestController
@RequestMapping("/api/p1")
public class ChatController {

    private final SupportAgentService agent;
    private final SseStreamer streamer;

    public ChatController(SupportAgentService agent, SseStreamer streamer) {
        this.agent = agent;
        this.streamer = streamer;
    }

    /** Server-Sent Events: {@code meta}, then one {@code step} per pipeline step, then {@code result} (or {@code error}). */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest req) {
        String conversationId = conversationId(req);
        return streamer.stream(sink -> {
            sink.send("meta", new ConversationStarted(conversationId));
            sink.send("result", agent.handle(conversationId, req.customerId(), req.message(), step -> sink.send("step", step)));
        });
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

    private static String conversationId(ChatRequest req) {
        return Text.isBlank(req.conversationId()) ? "conv-" + UUID.randomUUID().toString().substring(0, 8) : req.conversationId();
    }
}
