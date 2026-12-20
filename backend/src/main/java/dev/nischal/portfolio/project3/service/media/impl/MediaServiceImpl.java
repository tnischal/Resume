package dev.nischal.portfolio.project3.service.media.impl;

import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.common.llm.LlmCall;
import dev.nischal.portfolio.common.llm.LlmClient;
import dev.nischal.portfolio.common.llm.LlmRequest;
import dev.nischal.portfolio.common.llm.SpeechToTextClient;
import dev.nischal.portfolio.project3.config.BaCopilotProperties;
import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.response.InputDto;
import dev.nischal.portfolio.project3.entity.enums.InputKind;
import dev.nischal.portfolio.project3.service.generation.Prompts;
import dev.nischal.portfolio.project3.service.initiative.InitiativeService;
import dev.nischal.portfolio.project3.service.media.MediaService;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.List;
import java.util.Set;

@Service
public class MediaServiceImpl implements MediaService {

    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg", "image/webp", "image/gif");
    private static final int IMAGE_MAX_TOKENS = 2500;

    private final SpeechToTextClient speech;
    private final LlmClient llm;
    private final InitiativeService initiatives;
    private final BaCopilotProperties props;

    public MediaServiceImpl(SpeechToTextClient speech, LlmClient llm, InitiativeService initiatives, BaCopilotProperties props) {
        this.speech = speech;
        this.llm = llm;
        this.initiatives = initiatives;
        this.props = props;
    }

    @Override
    public InputDto transcribe(WorkspaceId ws, Long initiativeId, byte[] audio, String fileName, String label, String taskKey) {
        checkSize(audio);
        initiatives.detail(ws, initiativeId);   // ownership check before spending on the API
        SpeechToTextClient.Transcript t = speech.transcribe(audio, fileName);
        return initiatives.addInput(ws, initiativeId, InputKind.AUDIO_TRANSCRIPT,
                label == null || label.isBlank() ? "Recording: " + (fileName == null ? "audio" : fileName) : label,
                t.text(), taskKey);
    }

    @Override
    public InputDto readImage(WorkspaceId ws, Long initiativeId, byte[] image, String contentType, String label, String hint, String taskKey) {
        checkSize(image);
        if (contentType == null || !IMAGE_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Upload a PNG, JPEG, WebP or GIF image.");
        }
        initiatives.detail(ws, initiativeId);
        if (!llm.available()) throw new ServiceUnavailableException("Reading images needs the AI model: set OPENAI_API_KEY on the server.");
        String dataUrl = "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(image);
        String prompt = "Extract everything a business analyst needs from this image."
                + (hint == null || hint.isBlank() ? "" : " The BA says it shows: " + hint);
        LlmCall call = llm.complete(LlmRequest.text(Prompts.IMAGE_SYSTEM, prompt, IMAGE_MAX_TOKENS)
                        .withImages(List.of(dataUrl), props.visionModel()))
                .orElseThrow(() -> new ServiceUnavailableException("The AI model could not read the image. Please try again."));
        return initiatives.addInput(ws, initiativeId, InputKind.IMAGE_EXTRACT,
                label == null || label.isBlank() ? "Image notes" : label, call.response(), taskKey);
    }

    private void checkSize(byte[] bytes) {
        if (bytes == null || bytes.length == 0) throw new IllegalArgumentException("The file is empty.");
        if (bytes.length > props.maxUploadBytes()) {
            throw new IllegalArgumentException("The file is too large (max " + props.maxUploadBytes() / (1024 * 1024) + " MB).");
        }
    }
}
