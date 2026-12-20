package dev.nischal.portfolio.project2.entity.enums;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Meaning languages a reader can switch on or off. Declaration order is the display order:
 * English, then Nepali, Hindi and Gujarati (the verse itself is always shown first).
 */
public enum Language {
    EN("English", "englishMeaning", "englishExplanation"),
    NE("Nepali", "nepaliMeaning", "nepaliExplanation"),
    HI("Hindi", "hindiMeaning", "hindiExplanation"),
    GU("Gujarati", "gujaratiMeaning", "gujaratiExplanation");

    private final String label;
    private final String meaningField;
    private final String explanationField;

    Language(String label, String meaningField, String explanationField) {
        this.label = label;
        this.meaningField = meaningField;
        this.explanationField = explanationField;
    }

    /** Name of the MongoDB field that holds this language's explanations (shown after the meaning). */
    public String getExplanationField() {
        return explanationField;
    }

    /** Name of the MongoDB field that holds this language's meanings. */
    public String getMeaningField() {
        return meaningField;
    }

    public String getLabel() {
        return label;
    }

    /** Parses one code such as {@code "hi"}; {@code null} for an empty or unknown code (e.g. "off"). */
    public static Language parseOne(String code) {
        Set<Language> parsed = parseList(code);
        return parsed.size() == 1 ? parsed.iterator().next() : null;
    }

    /**
     * Parses a comma separated list such as {@code "EN,HI"}. Unknown codes are ignored;
     * an empty selection is allowed (verse only).
     */
    public static Set<Language> parseList(String csv) {
        Set<Language> result = EnumSet.noneOf(Language.class);
        if (csv == null || csv.isBlank()) {
            return result;
        }
        Arrays.stream(csv.split(","))
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .forEach(code -> {
                    for (Language language : values()) {
                        if (language.name().equals(code)) {
                            result.add(language);
                        }
                    }
                });
        return result;
    }
}
