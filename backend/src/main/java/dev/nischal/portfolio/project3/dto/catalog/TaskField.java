package dev.nischal.portfolio.project3.dto.catalog;

import java.util.List;

/**
 * One input the task asks for. The UI draws it from this config: {@code text}, {@code textarea} or {@code select}.
 * Every task also accepts free-form evidence (notes, audio, images, files), which is not listed here.
 */
public record TaskField(String key, String label, String type, boolean required, String placeholder, List<String> options) {
    public TaskField {
        options = options == null ? List.of() : List.copyOf(options);
        placeholder = placeholder == null ? "" : placeholder;
        type = type == null ? "textarea" : type;
    }
}
