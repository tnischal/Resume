package dev.nischal.portfolio.project2.dto;

import java.util.List;

/** Whether neural read-aloud is running, and the languages it can speak (e.g. {@code ["hi","ne","en"]}). */
public record TtsStatusDto(boolean available, List<String> languages) {
}
