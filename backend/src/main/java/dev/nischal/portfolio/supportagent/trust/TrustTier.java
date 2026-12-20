package dev.nischal.portfolio.supportagent.trust;

public enum TrustTier {
    TRUSTED, STANDARD, LOW;

    public static TrustTier of(int score) {
        if (score >= 80) return TRUSTED;
        if (score >= 50) return STANDARD;
        return LOW;
    }
}
