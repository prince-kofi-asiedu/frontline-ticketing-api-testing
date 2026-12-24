package com.frontline.tickets.repository;

import com.frontline.tickets.model.Event;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class EventRepository {

    private final Map<Long, Event> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public List<Event> findAll() {
        return store.values().stream().sorted(Comparator.comparing(Event::id)).toList();
    }

    public Optional<Event> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public boolean existsById(Long id) {
        return store.containsKey(id);
    }

    public Event save(Event event) {
        Long id = event.id() != null ? event.id() : sequence.incrementAndGet();
        Event saved = new Event(id, event.name(), event.venue(), event.startsAt());
        store.put(id, saved);
        return saved;
    }

    public void deleteById(Long id) {
        store.remove(id);
    }
}
