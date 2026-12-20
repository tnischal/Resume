package dev.nischal.portfolio.project2.service.speech.impl;

import tools.jackson.databind.json.JsonMapper;
import dev.nischal.portfolio.project2.config.ReaderProperties;
import dev.nischal.portfolio.project2.dto.TtsStatusDto;
import dev.nischal.portfolio.common.exception.ServiceUnavailableException;
import dev.nischal.portfolio.project2.exception.UnsupportedLanguageException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PiperSpeechServiceTest {

    private static final byte[] WAV = wav();

    private HttpServer piper;
    private final AtomicInteger synthCalls = new AtomicInteger();
    private final AtomicReference<String> lastBody = new AtomicReference<>();

    @BeforeEach
    void startFakePiper() throws Exception {
        piper = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        // Only the Hindi and English voices are installed; the Nepali one is configured but missing.
        piper.createContext("/voices", ex -> reply(ex, 200,
                "{\"hi_IN-priyamvada-medium\":{},\"en_US-amy-medium\":{}}".getBytes(StandardCharsets.UTF_8)));
        piper.createContext("/synthesize", ex -> {
            synthCalls.incrementAndGet();
            lastBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            reply(ex, 200, WAV);
        });
        piper.start();
    }

    @AfterEach
    void stop() {
        piper.stop(0);
    }

    private PiperSpeechService service(String url) {
        ReaderProperties.Tts tts = new ReaderProperties.Tts();
        tts.setUrl(url);
        tts.setVoices(Map.of("hi", "hi_IN-priyamvada-medium", "ne", "ne_NP-google-medium", "en", "en_US-amy-medium"));
        tts.setSpeakers(Map.of("ne", 0));
        tts.setLengthScale(Map.of("hi", 1.12));
        return new PiperSpeechService(tts, new JsonMapper(), HttpClient.newHttpClient());
    }

    private String url() {
        return "http://127.0.0.1:" + piper.getAddress().getPort();
    }

    @Test
    void statusListsOnlyLanguagesWhoseVoiceIsInstalled() {
        TtsStatusDto status = service(url()).status();
        assertThat(status.available()).isTrue();
        assertThat(status.languages()).containsExactlyInAnyOrder("hi", "en");
    }

    @Test
    void speaksWithTheLanguagesVoiceAndSettings() {
        byte[] audio = service(url()).synthesize("  राम राम  ", "HI", "female");
        assertThat(audio).isEqualTo(WAV);
        assertThat(lastBody.get())
                .contains("\"voice\":\"hi_IN-priyamvada-medium\"")
                .contains("\"text\":\"राम राम\"")
                .contains("\"length_scale\":1.12");
    }

    @Test
    void repeatsComeFromTheCache() {
        PiperSpeechService svc = service(url());
        svc.synthesize("राम", "hi", "female");
        svc.synthesize("राम", "hi", "female");
        assertThat(synthCalls.get()).isEqualTo(1);
    }

    @Test
    void missingVoiceOrUnknownLanguageIsUnsupportedNotTheDefaultVoice() {
        PiperSpeechService svc = service(url());
        assertThatThrownBy(() -> svc.synthesize("नमस्ते", "ne", "female")).isInstanceOf(UnsupportedLanguageException.class);
        assertThatThrownBy(() -> svc.synthesize("કેમ છો", "gu", "female")).isInstanceOf(UnsupportedLanguageException.class);
        assertThat(synthCalls.get()).isZero();
    }

    @Test
    void badTextOrStyleIsRejected() {
        PiperSpeechService svc = service(url());
        assertThatThrownBy(() -> svc.synthesize(" ", "hi", "female")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> svc.synthesize("x".repeat(401), "hi", "female")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> svc.synthesize("राम", "hi", "robot")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void switchedOffOrDownIsUnavailable() {
        assertThat(service("").status()).isEqualTo(new TtsStatusDto(false, List.of()));
        assertThatThrownBy(() -> service("").synthesize("राम", "hi", "female"))
                .isInstanceOf(ServiceUnavailableException.class);
        String deadUrl = url();
        piper.stop(0);
        assertThat(service(deadUrl).status().available()).isFalse();
    }

    @Test
    void cacheStaysWithinItsSize() {
        PiperSpeechService.AudioCache cache = new PiperSpeechService.AudioCache(250);
        cache.put("a", new byte[100]);
        cache.put("b", new byte[100]);
        cache.get("a");                       // a is now the most recently used
        cache.put("c", new byte[100]);        // evicts b
        assertThat(cache.get("b")).isNull();
        assertThat(cache.get("a")).isNotNull();
        assertThat(cache.size()).isLessThanOrEqualTo(250);
    }

    private static void reply(com.sun.net.httpserver.HttpExchange ex, int status, byte[] body) throws java.io.IOException {
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }

    private static byte[] wav() {
        byte[] b = new byte[64];
        b[0] = 'R'; b[1] = 'I'; b[2] = 'F'; b[3] = 'F';
        return b;
    }
}
