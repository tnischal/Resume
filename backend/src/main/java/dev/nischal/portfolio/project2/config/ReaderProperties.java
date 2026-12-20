package dev.nischal.portfolio.project2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Strongly typed application settings (prefix {@code app.p2}). Values come from application.yml
 * or environment variables, so behaviour can be tuned without code changes (Open/Closed).
 */
@ConfigurationProperties(prefix = "app.p2")
public class ReaderProperties {

    private final Search search = new Search();
    private final Protection protection = new Protection();
    private final Tts tts = new Tts();

    public Search getSearch() {
        return search;
    }

    public Protection getProtection() {
        return protection;
    }

    public Tts getTts() {
        return tts;
    }

    public static class Search {
        /** Results per page. */
        private int pageSize = 50;
        /** Minimum keyword length (characters). */
        private int minKeywordLength = 2;
        /** Maximum keyword length (characters). */
        private int maxKeywordLength = 60;

        public int getPageSize() { return pageSize; }
        public void setPageSize(int pageSize) { this.pageSize = pageSize; }
        public int getMinKeywordLength() { return minKeywordLength; }
        public void setMinKeywordLength(int minKeywordLength) { this.minKeywordLength = minKeywordLength; }
        public int getMaxKeywordLength() { return maxKeywordLength; }
        public void setMaxKeywordLength(int maxKeywordLength) { this.maxKeywordLength = maxKeywordLength; }
    }

    public static class Protection {
        /** Content API calls allowed per client per minute. */
        private int requestsPerMinute = 40;
        /** How long a page key stays valid, in minutes. */
        private int pageKeyTtlMinutes = 30;
        /** Max page keys kept per session (old ones are dropped). */
        private int maxKeysPerSession = 12;
        /** Max content requests that one page key may serve. */
        private int maxRequestsPerKey = 60;
        /** Block well-known scraping user agents (curl, wget, python-requests, headless browsers...). */
        private boolean blockBots = true;

        public int getRequestsPerMinute() { return requestsPerMinute; }
        public void setRequestsPerMinute(int requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }
        public int getPageKeyTtlMinutes() { return pageKeyTtlMinutes; }
        public void setPageKeyTtlMinutes(int pageKeyTtlMinutes) { this.pageKeyTtlMinutes = pageKeyTtlMinutes; }
        public int getMaxKeysPerSession() { return maxKeysPerSession; }
        public void setMaxKeysPerSession(int maxKeysPerSession) { this.maxKeysPerSession = maxKeysPerSession; }
        public int getMaxRequestsPerKey() { return maxRequestsPerKey; }
        public void setMaxRequestsPerKey(int maxRequestsPerKey) { this.maxRequestsPerKey = maxRequestsPerKey; }
        public boolean isBlockBots() { return blockBots; }
        public void setBlockBots(boolean blockBots) { this.blockBots = blockBots; }
    }

    /**
     * Read aloud with neural voices from a Piper TTS server (see piper/ and docker-compose.yml).
     * With no URL, /api/p2/tts reports itself unavailable and the browser reads with the device's own voices.
     */
    public static class Tts {
        /** Base URL of the Piper HTTP server, e.g. {@code http://piper:5000}. Empty: switched off. */
        private String url = "";
        /** Piper voice for each language code ({@code hi}, {@code ne}, {@code en}). Other languages get 422. */
        private Map<String, String> voices = new LinkedHashMap<>();
        /** Speaker id for multi-speaker voices, per language. */
        private Map<String, Integer> speakers = new HashMap<>();
        /** Piper length scale per language: above 1 speaks slower. */
        private Map<String, Double> lengthScale = new HashMap<>();
        /** Longest text accepted in one request (the app sends phrases of up to about 200 characters). */
        private int maxTextLength = 400;
        /** How long to wait for Piper to speak one phrase. */
        private int timeoutSeconds = 20;
        /** Memory for recently spoken phrases (WAV audio), so replaying a verse is instant. 0 switches it off. */
        private int cacheMegabytes = 24;

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public Map<String, String> getVoices() { return voices; }
        public void setVoices(Map<String, String> voices) { this.voices = voices; }
        public Map<String, Integer> getSpeakers() { return speakers; }
        public void setSpeakers(Map<String, Integer> speakers) { this.speakers = speakers; }
        public Map<String, Double> getLengthScale() { return lengthScale; }
        public void setLengthScale(Map<String, Double> lengthScale) { this.lengthScale = lengthScale; }
        public int getMaxTextLength() { return maxTextLength; }
        public void setMaxTextLength(int maxTextLength) { this.maxTextLength = maxTextLength; }
        public int getTimeoutSeconds() { return timeoutSeconds; }
        public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
        public int getCacheMegabytes() { return cacheMegabytes; }
        public void setCacheMegabytes(int cacheMegabytes) { this.cacheMegabytes = cacheMegabytes; }
    }
}
