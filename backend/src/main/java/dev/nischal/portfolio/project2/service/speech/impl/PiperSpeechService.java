package dev.nischal.portfolio.project2.service.speech.impl;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import dev.nischal.portfolio.project2.config.ReaderProperties;
import dev.nischal.portfolio.project2.dto.TtsStatusDto;
import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.project2.exception.UnsupportedLanguageException;
import dev.nischal.portfolio.project2.service.speech.SpeechService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Speaks text with a Piper TTS server ({@code python -m piper.http_server}, see piper/Dockerfile).
 *
 * <p>Piper's {@code POST /synthesize} takes {@code {text, voice, speaker_id, length_scale}} and returns WAV.
 * It quietly falls back to its default (English) voice when the named voice is not installed, so a language is
 * only offered once {@code GET /voices} confirms its voice is there.
 */
@Service
public class PiperSpeechService implements SpeechService {

    private static final Logger LOG = LoggerFactory.getLogger(PiperSpeechService.class);
    private static final String STYLE = "female";
    private static final Duration STATUS_TTL = Duration.ofSeconds(30);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    private final ReaderProperties.Tts settings;
    private final JsonMapper json;
    private final HttpClient http;
    private final AudioCache cache;

    private volatile TtsStatusDto status;
    private volatile long statusCheckedAt;

    @Autowired
    public PiperSpeechService(ReaderProperties properties, JsonMapper json) {
        this(properties.getTts(), json, HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
    }

    PiperSpeechService(ReaderProperties.Tts settings, JsonMapper json, HttpClient http) {
        this.settings = settings;
        this.json = json;
        this.http = http;
        this.cache = new AudioCache((long) Math.max(0, settings.getCacheMegabytes()) * 1024 * 1024);
    }

    @Override
    public TtsStatusDto status() {
        TtsStatusDto current = status;
        if (current != null && System.currentTimeMillis() - statusCheckedAt < STATUS_TTL.toMillis()) {
            return current;
        }
        current = checkStatus();
        status = current;
        statusCheckedAt = System.currentTimeMillis();
        return current;
    }

    private TtsStatusDto checkStatus() {
        if (baseUrl().isEmpty()) {
            return new TtsStatusDto(false, List.of());
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + "/voices"))
                    .timeout(CONNECT_TIMEOUT).GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                LOG.warn("Piper /voices answered {}", response.statusCode());
                return new TtsStatusDto(false, List.of());
            }
            Set<String> installed = new HashSet<>();
            json.readTree(response.body()).propertyNames().forEach(installed::add);
            List<String> languages = new ArrayList<>();
            settings.getVoices().forEach((language, voice) -> {
                if (installed.contains(voice)) {
                    languages.add(language);
                } else {
                    LOG.warn("Piper voice {} for '{}' is not installed", voice, language);
                }
            });
            return new TtsStatusDto(!languages.isEmpty(), List.copyOf(languages));
        } catch (IOException | JacksonException | IllegalArgumentException e) {
            LOG.warn("Piper is not reachable at {}: {}", baseUrl(), e.toString());
            return new TtsStatusDto(false, List.of());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new TtsStatusDto(false, List.of());
        }
    }

    @Override
    public byte[] synthesize(String text, String language, String style) {
        String phrase = text == null ? "" : text.strip();
        if (phrase.isEmpty() || phrase.length() > settings.getMaxTextLength()) {
            throw new IllegalArgumentException("The text must be 1 to " + settings.getMaxTextLength() + " characters.");
        }
        if (style != null && !STYLE.equalsIgnoreCase(style)) {
            throw new IllegalArgumentException("Unknown voice style.");
        }
        String lang = language == null ? "" : language.strip().toLowerCase(Locale.ROOT);
        String voice = settings.getVoices().get(lang);
        if (voice == null) {
            throw new UnsupportedLanguageException("No voice for this language.");
        }
        TtsStatusDto current = status();
        if (!current.available()) {
            throw new ServiceUnavailableException("The speech service is not running.");
        }
        if (!current.languages().contains(lang)) {
            throw new UnsupportedLanguageException("The voice for this language is not installed.");
        }

        String key = lang + '\u0000' + phrase;
        byte[] cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        byte[] audio = callPiper(phrase, lang, voice);
        cache.put(key, audio);
        return audio;
    }

    private byte[] callPiper(String text, String lang, String voice) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", text);
        body.put("voice", voice);
        Integer speaker = settings.getSpeakers().get(lang);
        if (speaker != null) {
            body.put("speaker_id", speaker);
        }
        Double lengthScale = settings.getLengthScale().get(lang);
        if (lengthScale != null) {
            body.put("length_scale", lengthScale);
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + "/synthesize"))
                    .timeout(Duration.ofSeconds(Math.max(1, settings.getTimeoutSeconds())))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                    .build();
            HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            byte[] audio = response.body();
            if (response.statusCode() != 200 || !isWav(audio)) {
                LOG.warn("Piper /synthesize answered {} ({} bytes) for '{}'", response.statusCode(),
                        audio == null ? 0 : audio.length, lang);
                throw new ServiceUnavailableException("The speech service could not read this text.");
            }
            return audio;
        } catch (IOException e) {
            status = null;   // check again on the next request
            throw new ServiceUnavailableException("The speech service is not responding.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnavailableException("Interrupted.", e);
        }
    }

    private String baseUrl() {
        String url = settings.getUrl() == null ? "" : settings.getUrl().strip();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static boolean isWav(byte[] audio) {
        return audio != null && audio.length > 44
                && audio[0] == 'R' && audio[1] == 'I' && audio[2] == 'F' && audio[3] == 'F';
    }

    /** Least-recently-used memory of spoken phrases, limited by total size rather than by count. */
    static final class AudioCache {
        private final long maxBytes;
        private final LinkedHashMap<String, byte[]> entries = new LinkedHashMap<>(64, 0.75f, true);
        private long bytes;

        AudioCache(long maxBytes) {
            this.maxBytes = maxBytes;
        }

        synchronized byte[] get(String key) {
            return entries.get(key);
        }

        synchronized void put(String key, byte[] audio) {
            if (audio.length > maxBytes) {
                return;
            }
            byte[] old = entries.put(key, audio);
            bytes += audio.length - (old == null ? 0 : old.length);
            var it = entries.entrySet().iterator();
            while (bytes > maxBytes && it.hasNext()) {
                bytes -= it.next().getValue().length;
                it.remove();
            }
        }

        synchronized long size() {
            return bytes;
        }
    }
}
