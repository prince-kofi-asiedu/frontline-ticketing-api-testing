package com.frontline.tickets.service;

import com.frontline.tickets.dto.ClaimRequest;
import com.frontline.tickets.dto.ClaimResponse;
import com.frontline.tickets.dto.ClaimResult;
import com.frontline.tickets.dto.EventResponse;
import com.frontline.tickets.dto.TicketTypeResponse;
import com.frontline.tickets.exception.EventStartedException;
import com.frontline.tickets.exception.IdempotencyKeyReusedException;
import com.frontline.tickets.exception.InvalidIdempotencyKeyException;
import com.frontline.tickets.exception.NotFoundException;
import com.frontline.tickets.exception.SoldOutException;
import com.frontline.tickets.model.Claim;
import com.frontline.tickets.repository.ClaimRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ClaimService {

    private final ClaimRepository claims;
    private final EventService eventService;
    private final TicketTypeService ticketTypeService;
    private final Clock clock;

    public ClaimService(ClaimRepository claims, EventService eventService,
            TicketTypeService ticketTypeService, Clock clock) {
        this.claims = claims;
        this.eventService = eventService;
        this.ticketTypeService = ticketTypeService;
        this.clock = clock;
    }

    // One lock covers the key lookup, the count and the save, because they must happen as one step.
    // Thread-safe collections protect each of them only on its own.
    public synchronized ClaimResult claim(Long eventId, String key, ClaimRequest request) {
        if (key.isBlank()) {
            throw new InvalidIdempotencyKeyException();
        }
        return claims.findByIdempotencyKey(key)
                .map(claim -> replay(claim, eventId, request))
                .orElseGet(() -> issueTicket(eventId, key, request));
    }

    private ClaimResult replay(Claim claim, Long eventId, ClaimRequest request) {
        if (!hasSameDetails(claim, eventId, request)) {
            throw new IdempotencyKeyReusedException();
        }
        return new ClaimResult(toResponse(claim), false);
    }

    private boolean hasSameDetails(Claim claim, Long eventId, ClaimRequest request) {
        return claim.eventId().equals(eventId)
                && claim.ticketTypeId().equals(request.ticketTypeId())
                && claim.buyerName().equals(request.buyerName())
                && claim.buyerEmail().equals(request.buyerEmail());
    }

    private ClaimResult issueTicket(Long eventId, String key, ClaimRequest request) {
        EventResponse event = eventService.get(eventId);
        TicketTypeResponse type = ticketTypeService.get(eventId, request.ticketTypeId());
        requireOnSale(event, type);

        Claim saved = claims.save(new Claim(
                null, key,
                event.id(), event.name(), event.venue(), event.startsAt(),
                type.id(), type.name(), type.price(),
                request.buyerName(), request.buyerEmail(),
                clock.instant()));
        return new ClaimResult(toResponse(saved), true);
    }

    private void requireOnSale(EventResponse event, TicketTypeResponse type) {
        if (hasStarted(event)) {
            throw new EventStartedException(event.id());
        }
        if (!hasPlacesLeft(type)) {
            throw new SoldOutException(event.id(), type.id());
        }
    }

    public ClaimResponse get(Long eventId, Long id) {
        return claims.findById(id)
                .filter(claim -> claim.eventId().equals(eventId))
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException(
                        "Claim " + id + " not found for event " + eventId));
    }

    public List<ClaimResponse> listForEvent(Long eventId) {
        List<Claim> found = claims.findByEventId(eventId);
        if (found.isEmpty()) {
            eventService.get(eventId); // 404 if the event does not exist
        }
        return found.stream().map(this::toResponse).toList();
    }

    public boolean canClaimForEvent(Long eventId) {
        return eventService.exists(eventId)
                && !hasStarted(eventService.get(eventId))
                && ticketTypeService.listForEvent(eventId).stream().anyMatch(this::hasPlacesLeft);
    }

    public boolean canClaim(TicketTypeResponse type) {
        return !hasStarted(eventService.get(type.eventId())) && hasPlacesLeft(type);
    }

    private boolean hasPlacesLeft(TicketTypeResponse type) {
        return claims.countByTicketTypeId(type.id()) < type.capacity();
    }

    // Sales close at the exact start time
    private boolean hasStarted(EventResponse event) {
        return !LocalDateTime.now(clock).isBefore(event.startsAt());
    }

    private ClaimResponse toResponse(Claim claim) {
        return new ClaimResponse(
                claim.id(),
                claim.eventId(),
                claim.eventName(),
                claim.venue(),
                claim.startsAt(),
                claim.ticketTypeId(),
                claim.ticketTypeName(),
                claim.price(),
                claim.buyerName(),
                claim.claimedAt());
    }
}
