package dev.nischal.portfolio.project2.service.speech;

import dev.nischal.portfolio.project2.dto.TtsStatusDto;

/** Text to speech for the reader's Listen buttons. */
public interface SpeechService {

    /** Whether speech is available and for which languages. Never throws. */
    TtsStatusDto status();

    /**
     * Speaks one phrase and returns WAV audio.
     *
     * @throws IllegalArgumentException     empty or too long text, unknown style
     * @throws dev.nischal.portfolio.project2.exception.UnsupportedLanguageException no voice for this language
     * @throws dev.nischal.portfolio.common.exception.ServiceUnavailableException   the TTS server is off, down or failed
     */
    byte[] synthesize(String text, String language, String style);
}
