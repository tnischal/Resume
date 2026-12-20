package dev.nischal.portfolio.common.llm;

import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** OpenAI Audio Transcriptions API ({@code POST /audio/transcriptions}, multipart). */
@Slf4j
@Component
public class OpenAiSpeechToTextClient implements SpeechToTextClient {

    private final OpenAiHttp openAi;
    private final TranscriptionProperties props;
    private final LlmBudget budget;

    public OpenAiSpeechToTextClient(OpenAiHttp openAi, TranscriptionProperties props, LlmBudget budget) {
        this.openAi = openAi;
        this.props = props;
        this.budget = budget;
    }

    @Override
    public boolean available() {
        return openAi.client().isPresent() && budget.hasRoom();
    }

    @Override
    public Transcript transcribe(byte[] audio, String fileName) {
        RestClient http = openAi.client().orElseThrow(() ->
                new ServiceUnavailableException("Audio transcription is off: set OPENAI_API_KEY on the server."));
        if (!budget.tryConsume()) throw new ServiceUnavailableException("Today's AI budget is used up. Please try again tomorrow.");
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("model", props.model());
        form.add("file", new ByteArrayResource(audio) {
            @Override
            public String getFilename() {
                return fileName == null || fileName.isBlank() ? "audio.webm" : fileName;
            }
        });
        long t0 = System.currentTimeMillis();
        try {
            JsonNode res = http.post().uri("/audio/transcriptions")
                    .contentType(MediaType.MULTIPART_FORM_DATA).body(form)
                    .retrieve().body(JsonNode.class);
            String text = res == null ? "" : res.path("text").asString("").trim();
            if (text.isEmpty()) throw new ServiceUnavailableException("No speech was found in the recording.");
            return new Transcript(text, props.model(), System.currentTimeMillis() - t0);
        } catch (RestClientException e) {
            log.warn("Transcription failed: {}", e.toString());
            throw new ServiceUnavailableException("The transcription service is not responding. Please try again.", e);
        }
    }
}
