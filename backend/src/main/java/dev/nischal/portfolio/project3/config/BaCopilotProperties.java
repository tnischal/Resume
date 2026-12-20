package dev.nischal.portfolio.project3.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * BA Copilot settings ({@code app.p3.*}). Limits keep a public demo cheap and the in-memory database small.
 *
 * @param visionModel           model that reads images (whiteboards, screenshots); blank uses the default LLM
 * @param maxContextChars       budget for prior artifacts and inputs sent in full; the rest is retrieved by relevance
 * @param maxGuardrailChars     guardrail documents are always sent, up to this size
 * @param retrievalTopK         passages retrieved from company documents and initiative memory
 * @param chunkChars            size of a searchable passage
 * @param maxQuestions          clarifying questions asked before drafting, at most
 * @param draftMaxTokens        output budget for one document
 * @param maxDocChars           largest company document accepted
 * @param maxDocsPerWorkspace   company documents per workspace
 * @param maxInitiatives        initiatives per workspace
 * @param maxInputsPerInitiative evidence items per initiative
 * @param maxInputChars         largest single input
 * @param maxUploadBytes        largest audio or image upload
 * @param retentionDays         workspaces idle this long are deleted
 * @param streamTimeoutSeconds  longest a generation stream may stay open
 */
@ConfigurationProperties(prefix = "app.p3")
public record BaCopilotProperties(String visionModel, int maxContextChars, int maxGuardrailChars, int retrievalTopK,
                                  int chunkChars, int maxQuestions, int draftMaxTokens, int maxDocChars,
                                  int maxDocsPerWorkspace, int maxInitiatives, int maxInputsPerInitiative,
                                  int maxInputChars, long maxUploadBytes, int retentionDays, int streamTimeoutSeconds) {

    public BaCopilotProperties {
        maxContextChars = positive(maxContextChars, 28_000);
        maxGuardrailChars = positive(maxGuardrailChars, 6_000);
        retrievalTopK = positive(retrievalTopK, 8);
        chunkChars = positive(chunkChars, 1_200);
        maxQuestions = positive(maxQuestions, 5);
        draftMaxTokens = positive(draftMaxTokens, 8_000);
        maxDocChars = positive(maxDocChars, 150_000);
        maxDocsPerWorkspace = positive(maxDocsPerWorkspace, 25);
        maxInitiatives = positive(maxInitiatives, 15);
        maxInputsPerInitiative = positive(maxInputsPerInitiative, 60);
        maxInputChars = positive(maxInputChars, 40_000);
        maxUploadBytes = maxUploadBytes > 0 ? maxUploadBytes : 10L * 1024 * 1024;
        retentionDays = positive(retentionDays, 7);
        streamTimeoutSeconds = positive(streamTimeoutSeconds, 300);
    }

    private static int positive(int value, int fallback) {
        return value > 0 ? value : fallback;
    }
}
