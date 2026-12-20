package dev.nischal.portfolio.project3.service.media;

import dev.nischal.portfolio.project3.config.WorkspaceId;
import dev.nischal.portfolio.project3.dto.response.InputDto;

/** Multimodal input: recordings become transcripts and images become text, both saved as initiative evidence. */
public interface MediaService {

    InputDto transcribe(WorkspaceId ws, Long initiativeId, byte[] audio, String fileName, String label, String taskKey);

    /** @param contentType image/png, image/jpeg, image/webp or image/gif */
    InputDto readImage(WorkspaceId ws, Long initiativeId, byte[] image, String contentType, String label, String hint, String taskKey);
}
