package dev.nischal.portfolio.project1.service.trace;

/** Colour of a step in the "behind the scenes" timeline. */
public enum StepStatus {
    OK, INFO, WARN, ERROR;

    public String code() {
        return name().toLowerCase();
    }
}
