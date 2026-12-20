package dev.nischal.portfolio.project1.service.agent.model;

/** Account facts the risk engine and the trust step use (live sandbox rows plus summarised history). */
public record CustomerFacts(long accountAgeDays, int orders12m, int refunded12m, int claims30d) {
}
