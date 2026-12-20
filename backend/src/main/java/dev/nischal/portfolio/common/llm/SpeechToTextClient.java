package dev.nischal.portfolio.common.llm;

/** Port to a speech-to-text model: turns a recording into text. */
public interface SpeechToTextClient {

    /** The text of one recording, with what it cost to make. */
    record Transcript(String text, String model, long latencyMs) {
    }

    /** True when an API key is configured. */
    boolean available();

    /**
     * @param audio    the recording (webm, mp3, m4a, wav, ...)
     * @param fileName the original name; the provider reads the format from its extension
     * @throws dev.nischal.portfolio.common.exception.ServiceUnavailableException no key, or the call failed
     */
    Transcript transcribe(byte[] audio, String fileName);
}
