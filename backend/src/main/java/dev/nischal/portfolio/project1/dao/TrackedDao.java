package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.common.exception.NotFoundException;
import dev.nischal.portfolio.project1.entity.Identifiable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Base class for every DAO. It owns the one rule all writes share: persist the row and report the
 * change to the {@link ChangeTracker}, so the playground can show a DB diff for any action.
 * Subclasses add the table's business-meaningful operations (e.g. {@code markDelivered}).
 *
 * @param <E> entity type
 * @param <R> its Spring Data repository
 */
public abstract class TrackedDao<E extends Identifiable, R extends JpaRepository<E, Long>> {

    protected final R repository;
    protected final ChangeTracker tracker;
    private final String table;
    private final String label;

    protected TrackedDao(R repository, ChangeTracker tracker, String table, String label) {
        this.repository = repository;
        this.tracker = tracker;
        this.table = table;
        this.label = label;
    }

    public E get(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(label, id));
    }

    public Optional<E> find(Long id) {
        return repository.findById(id);
    }

    public List<E> findAllSortedById() {
        return repository.findAll(Sort.by("id"));
    }

    public long count() {
        return repository.count();
    }

    public void deleteAll() {
        repository.deleteAllInBatch();
    }

    /** Saves a new row and records an INSERT. */
    protected E insert(E entity) {
        repository.save(entity);
        tracker.inserted(table, entity.getId(), entity);
        return entity;
    }

    /** Applies {@code change} to the row, saves it and records an UPDATE with only the changed columns. */
    protected E update(E entity, Consumer<E> change) {
        Map<String, Object> before = tracker.snapshot(entity);
        change.accept(entity);
        repository.save(entity);
        tracker.updated(table, entity.getId(), before, entity);
        return entity;
    }
}
