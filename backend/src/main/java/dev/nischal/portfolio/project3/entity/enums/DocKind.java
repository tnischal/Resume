package dev.nischal.portfolio.project3.entity.enums;

/** What a company document is for. Guardrails are always sent in full; the rest is retrieved by relevance. */
public enum DocKind {
    POLICY, GUARDRAIL, TEMPLATE, STANDARD, GLOSSARY, REFERENCE
}
