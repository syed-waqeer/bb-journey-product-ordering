package com.productordering.repository;

import com.productordering.exception.ApiException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Thread-safe in-memory store. Swap the subclasses for JPA or Mongo repositories in a real service. */
public abstract class InMemoryRepository<T> {

    private final Map<String, T> store = new ConcurrentSkipListMap<>();
    private final Function<T, String> idOf;

    protected InMemoryRepository(Function<T, String> idOf) {
        this.idOf = idOf;
    }

    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    public Optional<T> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public T save(T entity) {
        store.put(idOf.apply(entity), entity);
        return entity;
    }

    /** Stores a new entity and fails if the id is already taken. */
    public T insert(T entity) {
        String id = idOf.apply(entity);
        if (store.putIfAbsent(id, entity) != null) {
            throw ApiException.conflict("A resource with id " + id + " already exists");
        }
        return entity;
    }

    /** Replaces an entity under a lock, so concurrent updates cannot overwrite each other. */
    public synchronized Optional<T> update(String id, UnaryOperator<T> change) {
        T current = store.get(id);
        if (current == null) {
            return Optional.empty();
        }
        T updated = change.apply(current);
        // replace() returns null if the entity was deleted in the meantime
        return store.replace(id, updated) == null ? Optional.empty() : Optional.of(updated);
    }

    public boolean deleteById(String id) {
        return store.remove(id) != null;
    }
}
