package dev.nischal.portfolio.project1.dto.response;

import dev.nischal.portfolio.project1.dto.DbChange;

import java.util.List;

/** Any data-admin write: the saved row plus the row-level DB diff it caused. */
public record MutationResult<T>(T result, List<DbChange> dbChanges) {
}
