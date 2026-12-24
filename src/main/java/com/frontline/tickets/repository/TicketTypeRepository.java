package com.frontline.tickets.repository;

import com.frontline.tickets.model.TicketType;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class TicketTypeRepository {

    private final Map<Long, TicketType> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public List<TicketType> findByEventId(Long eventId) {
        return store.values().stream()
                .filter(ticketType -> ticketType.eventId().equals(eventId))
                .sorted(Comparator.comparing(TicketType::id))
                .toList();
    }

    public Optional<TicketType> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public TicketType save(TicketType ticketType) {
        Long id = ticketType.id() != null ? ticketType.id() : sequence.incrementAndGet();
        TicketType saved = new TicketType(
                id,
                ticketType.eventId(),
                ticketType.name(),
                ticketType.price(),
                ticketType.capacity());
        store.put(id, saved);
        return saved;
    }

    public void deleteById(Long id) {
        store.remove(id);
    }
}
