package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.service.trust.TrustTier;

/** A customer as listed in the playground (no PII beyond the display name). */
public record CustomerSummary(Long id, String name, String persona, String personaHint, int trustScore, TrustTier trustTier,
                              boolean flagged, boolean vip, long accountAgeDays, long orderCount) {
}
