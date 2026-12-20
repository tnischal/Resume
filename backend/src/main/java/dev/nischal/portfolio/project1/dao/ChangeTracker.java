package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.dto.DbChange;
import dev.nischal.portfolio.project1.dto.response.MutationResult;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Collects row-level changes made while handling one request (one thread).
 * Every write goes through a {@link TrackedDao}, which reports here, so the UI can show
 * exactly which rows were inserted or updated and which columns changed.
 */
@Component
public class ChangeTracker {

    private final ThreadLocal<List<DbChange>> changes = ThreadLocal.withInitial(ArrayList::new);
    private final JsonMapper mapper;

    public ChangeTracker(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** Starts a fresh unit of work on this thread. */
    public void start() {
        changes.get().clear();
    }

    /** Returns and clears the changes recorded on this thread. */
    public List<DbChange> drain() {
        List<DbChange> out = new ArrayList<>(changes.get());
        changes.get().clear();
        return out;
    }

    /** Runs one unit of work and returns its result together with every row it changed. */
    public <T> MutationResult<T> capture(Supplier<T> work) {
        start();
        try {
            T result = work.get();
            return new MutationResult<>(result, drain());
        } finally {
            changes.get().clear();
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> snapshot(Object entity) {
        if (entity == null) return null;
        return new LinkedHashMap<>(mapper.convertValue(entity, Map.class));
    }

    public void inserted(String table, Object id, Object entity) {
        changes.get().add(new DbChange(table, "INSERT", id, null, snapshot(entity)));
    }

    /** Records only the columns that actually changed. */
    public void updated(String table, Object id, Map<String, Object> before, Object entityAfter) {
        Map<String, Object> after = snapshot(entityAfter);
        Map<String, Object> b = new LinkedHashMap<>();
        Map<String, Object> a = new LinkedHashMap<>();
        after.forEach((k, v) -> {
            Object old = before == null ? null : before.get(k);
            if (old == null ? v != null : !old.equals(v)) {
                b.put(k, old);
                a.put(k, v);
            }
        });
        if (!a.isEmpty()) changes.get().add(new DbChange(table, "UPDATE", id, b, a));
    }
}
