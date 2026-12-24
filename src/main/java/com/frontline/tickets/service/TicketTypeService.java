package com.frontline.tickets.service;

import com.frontline.tickets.dto.TicketTypeRequest;
import com.frontline.tickets.dto.TicketTypeResponse;
import com.frontline.tickets.exception.NotFoundException;
import com.frontline.tickets.model.TicketType;
import com.frontline.tickets.repository.EventRepository;
import com.frontline.tickets.repository.TicketTypeRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class TicketTypeService {

    private final TicketTypeRepository ticketTypes;
    private final EventRepository events;

    public TicketTypeService(TicketTypeRepository ticketTypes, EventRepository events) {
        this.ticketTypes = ticketTypes;
        this.events = events;
    }

    public List<TicketTypeResponse> listForEvent(Long eventId) {
        requireEvent(eventId);
        return ticketTypes.findByEventId(eventId).stream()
                .map(this::toResponse)
                .toList();
    }

    public TicketTypeResponse get(Long eventId, Long id) {
        return toResponse(find(eventId, id));
    }

    public TicketTypeResponse create(Long eventId, TicketTypeRequest request) {
        requireEvent(eventId);
        return save(new TicketType(
                null, eventId, request.name(), request.price(), request.capacity()));
    }

    public TicketTypeResponse update(Long eventId, Long id, TicketTypeRequest request) {
        find(eventId, id);
        return save(new TicketType(
                id, eventId, request.name(), request.price(), request.capacity()));
    }

    public void delete(Long eventId, Long id) {
        find(eventId, id);
        ticketTypes.deleteById(id);
    }

    private TicketType find(Long eventId, Long id) {
        requireEvent(eventId);
        return ticketTypes.findById(id)
                .filter(ticketType -> ticketType.eventId().equals(eventId))
                .orElseThrow(() -> new NotFoundException(
                        "Ticket type " + id + " not found for event " + eventId));
    }

    private void requireEvent(Long eventId) {
        if (!events.existsById(eventId)) {
            throw new NotFoundException("Event " + eventId + " not found");
        }
    }

    private TicketTypeResponse save(TicketType ticketType) {
        return toResponse(ticketTypes.save(ticketType));
    }

    private TicketTypeResponse toResponse(TicketType ticketType) {
        return new TicketTypeResponse(
                ticketType.id(),
                ticketType.eventId(),
                ticketType.name(),
                ticketType.price(),
                ticketType.capacity());
    }
}
