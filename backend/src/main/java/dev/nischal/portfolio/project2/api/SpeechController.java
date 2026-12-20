package dev.nischal.portfolio.project2.api;

import dev.nischal.portfolio.project2.dto.TtsRequest;
import dev.nischal.portfolio.project2.dto.TtsStatusDto;
import dev.nischal.portfolio.project2.service.speech.SpeechService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read aloud with neural voices. Like the rest of /api it needs the reader's session and the client header
 * (ApiGuardInterceptor), and counts towards the per-minute request limit.
 *
 * <ul>
 *   <li>{@code GET /api/p2/tts/status}: {@code {available, languages}}; the app reads the other languages with the
 *       device's own voices.</li>
 *   <li>{@code POST /api/p2/tts} with {@code {text, language, style}}: WAV audio. 400 bad text, 422 no voice for the
 *       language, 503 the speech server is off or down.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/p2/tts")
public class SpeechController {

    private static final MediaType WAV = MediaType.parseMediaType("audio/wav");

    private final SpeechService speechService;

    public SpeechController(SpeechService speechService) {
        this.speechService = speechService;
    }

    @GetMapping("/status")
    public TtsStatusDto status() {
        return speechService.status();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> speak(@RequestBody TtsRequest request) {
        byte[] audio = speechService.synthesize(request.text(), request.language(), request.style());
        return ResponseEntity.ok().contentType(WAV).contentLength(audio.length).body(audio);
    }
}
