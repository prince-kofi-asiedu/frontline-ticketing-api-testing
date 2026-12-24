package com.frontline.tickets.repository;

import com.frontline.tickets.model.Claim;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class ClaimRepository {

    private final Map<Long, Claim> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Optional<Claim> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Claim> findByEventId(Long eventId) {
        return store.values().stream()
                .filter(claim -> claim.eventId().equals(eventId))
                .sorted(Comparator.comparing(Claim::id))
                .toList();
    }

    public Optional<Claim> findByIdempotencyKey(String key) {
        return store.values().stream()
                .filter(claim -> claim.idempotencyKey().equals(key))
                .findFirst();
    }

    public long countByTicketTypeId(Long ticketTypeId) {
        return store.values().stream()
                .filter(claim -> claim.ticketTypeId().equals(ticketTypeId))
                .count();
    }

    public Claim save(Claim claim) {
        Claim saved = new Claim(
                sequence.incrementAndGet(),
                claim.idempotencyKey(),
                claim.eventId(),
                claim.eventName(),
                claim.venue(),
                claim.startsAt(),
                claim.ticketTypeId(),
                claim.ticketTypeName(),
                claim.price(),
                claim.buyerName(),
                claim.buyerEmail(),
                claim.claimedAt());
        store.put(saved.id(), saved);
        return saved;
    }
}
