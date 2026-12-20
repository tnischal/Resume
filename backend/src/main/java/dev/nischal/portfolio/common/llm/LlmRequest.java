package dev.nischal.portfolio.common.llm;

import java.util.List;

/**
 * One request to the model, for callers that need more than plain text: images (vision), the hosted web search tool,
 * or a different model than the default.
 *
 * @param system    instructions
 * @param prompt    the user's text
 * @param maxTokens output budget
 * @param images    data URLs ({@code data:image/png;base64,...}) sent with the prompt; empty for text only
 * @param webSearch lets the model search the web (OpenAI hosted {@code web_search} tool) and cite what it found
 * @param model     model override; null uses the configured default
 */
public record LlmRequest(String system, String prompt, int maxTokens, List<String> images, boolean webSearch, String model) {

    public LlmRequest {
        images = images == null ? List.of() : List.copyOf(images);
    }

    public static LlmRequest text(String system, String prompt, int maxTokens) {
        return new LlmRequest(system, prompt, maxTokens, List.of(), false, null);
    }

    public LlmRequest withImages(List<String> dataUrls, String visionModel) {
        return new LlmRequest(system, prompt, maxTokens, dataUrls, webSearch, visionModel);
    }

    public LlmRequest withWebSearch() {
        return new LlmRequest(system, prompt, maxTokens, images, true, model);
    }
}
