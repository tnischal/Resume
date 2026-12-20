package dev.nischal.portfolio.project3.config;

import java.util.UUID;

/**
 * The visitor's private workspace, sent by the browser in the {@code X-Workspace-Id} header (a random UUID kept in
 * local storage). There are no accounts on the demo, so this is what keeps one visitor's data apart from another's.
 * In production it would come from the signed-in user's token.
 */
public record WorkspaceId(String value) {

    public static final String HEADER = "X-Workspace-Id";

    public WorkspaceId {
        try {
            value = UUID.fromString(value == null ? "" : value.trim()).toString();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Missing or invalid " + HEADER + " header.");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
