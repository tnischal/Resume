package dev.nischal.portfolio.common.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Speech-to-text settings ({@code app.transcription.*}). Uses the same {@code OPENAI_API_KEY} as the LLM.
 *
 * @param model transcription model id
 */
@ConfigurationProperties(prefix = "app.transcription")
public record TranscriptionProperties(String model) {
    public TranscriptionProperties {
        if (model == null || model.isBlank()) model = "gpt-4o-mini-transcribe";
    }
}
