package com.frontline.tickets.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

import com.frontline.tickets.dto.EventRequest;
import com.frontline.tickets.dto.EventResponse;
import com.frontline.tickets.service.ClaimService;
import com.frontline.tickets.service.EventService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final ClaimService claimService;

    public EventController(EventService eventService, ClaimService claimService) {
        this.eventService = eventService;
        this.claimService = claimService;
    }

    @GetMapping
    public List<EventResponse> list() {
        return eventService.list();
    }

    // Used only when the client sends "Accept: application/hal+json"
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public CollectionModel<EntityModel<EventResponse>> listWithLinks() {
        List<EntityModel<EventResponse>> events = eventService.list().stream()
                .map(this::withSelfLink)
                .toList();
        return CollectionModel.of(events, linkTo(EventController.class).withSelfRel());
    }

    @GetMapping("/{id}")
    public EntityModel<EventResponse> get(@PathVariable Long id) {
        EventResponse event = eventService.get(id);
        return withAllLinks(event);
    }

    @PostMapping
    public ResponseEntity<EntityModel<EventResponse>> create(
            @Valid @RequestBody EventRequest request) {
        EventResponse created = eventService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(withAllLinks(created));
    }

    @PutMapping("/{id}")
    public EntityModel<EventResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request) {
        EventResponse updated = eventService.update(id, request);
        return withAllLinks(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<EventResponse> withAllLinks(EventResponse event) {
        EntityModel<EventResponse> body = withSelfLink(event);
        body.add(linkTo(EventController.class).withRel("events"));
        body.add(linkTo(TicketTypeController.class, event.id())
                .withRel(LinkRelations.TICKET_TYPES));
        if (claimService.canClaimForEvent(event.id())) {
            body.add(linkTo(ClaimController.class, event.id())
                    .withRel(LinkRelations.CLAIM_TICKET));
        }
        return body;
    }

    private EntityModel<EventResponse> withSelfLink(EventResponse event) {
        EntityModel<EventResponse> body = EntityModel.of(event);
        body.add(linkTo(EventController.class).slash(event.id()).withSelfRel());
        return body;
    }
}
