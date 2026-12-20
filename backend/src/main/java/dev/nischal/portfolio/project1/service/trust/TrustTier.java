package dev.nischal.portfolio.project1.service.trust;

public enum TrustTier {
    TRUSTED, STANDARD, LOW;

    public static TrustTier of(int score) {
        if (score >= 80) return TRUSTED;
        if (score >= 50) return STANDARD;
        return LOW;
    }
}
