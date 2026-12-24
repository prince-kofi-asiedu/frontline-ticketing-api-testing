package com.frontline.tickets.service;

import com.frontline.tickets.dto.EventRequest;
import com.frontline.tickets.dto.EventResponse;
import com.frontline.tickets.exception.NotFoundException;
import com.frontline.tickets.model.Event;
import com.frontline.tickets.repository.EventRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class EventService {

    private final EventRepository events;

    public EventService(EventRepository events) {
        this.events = events;
    }

    public List<EventResponse> list() {
        return events.findAll().stream().map(this::toResponse).toList();
    }

    public EventResponse get(Long id) {
        return toResponse(find(id));
    }

    public boolean exists(Long id) {
        return events.existsById(id);
    }

    public EventResponse create(EventRequest request) {
        return save(null, request);
    }

    public EventResponse update(Long id, EventRequest request) {
        find(id);
        return save(id, request);
    }

    public void delete(Long id) {
        find(id);
        events.deleteById(id);
    }

    private Event find(Long id) {
        return events.findById(id)
                .orElseThrow(() -> new NotFoundException("Event " + id + " not found"));
    }

    private EventResponse save(Long id, EventRequest request) {
        Event event = new Event(id, request.name(), request.venue(), request.startsAt());
        return toResponse(events.save(event));
    }

    private EventResponse toResponse(Event event) {
        return new EventResponse(event.id(), event.name(), event.venue(), event.startsAt());
    }
}
