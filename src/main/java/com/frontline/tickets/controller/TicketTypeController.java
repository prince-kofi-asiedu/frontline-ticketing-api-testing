package com.frontline.tickets.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

import com.frontline.tickets.dto.TicketTypeRequest;
import com.frontline.tickets.dto.TicketTypeResponse;
import com.frontline.tickets.service.ClaimService;
import com.frontline.tickets.service.TicketTypeService;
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
@RequestMapping("/api/events/{eventId}/ticket-types")
public class TicketTypeController {

    private final TicketTypeService ticketTypeService;
    private final ClaimService claimService;

    public TicketTypeController(TicketTypeService ticketTypeService, ClaimService claimService) {
        this.ticketTypeService = ticketTypeService;
        this.claimService = claimService;
    }

    @GetMapping
    public List<TicketTypeResponse> list(@PathVariable Long eventId) {
        return ticketTypeService.listForEvent(eventId);
    }

    // Used only when the client sends "Accept: application/hal+json"
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public CollectionModel<EntityModel<TicketTypeResponse>> listWithLinks(
            @PathVariable Long eventId) {
        List<EntityModel<TicketTypeResponse>> types = ticketTypeService
                .listForEvent(eventId).stream()
                .map(this::withSelfAndClaimLinks)
                .toList();
        CollectionModel<EntityModel<TicketTypeResponse>> body = CollectionModel.of(types);
        body.add(linkTo(TicketTypeController.class, eventId).withSelfRel());
        body.add(linkTo(EventController.class).slash(eventId).withRel(LinkRelations.EVENT));
        return body;
    }

    @GetMapping("/{id}")
    public EntityModel<TicketTypeResponse> get(@PathVariable Long eventId, @PathVariable Long id) {
        TicketTypeResponse type = ticketTypeService.get(eventId, id);
        return withAllLinks(type);
    }

    @PostMapping
    public ResponseEntity<EntityModel<TicketTypeResponse>> create(
            @PathVariable Long eventId,
            @Valid @RequestBody TicketTypeRequest request) {
        TicketTypeResponse created = ticketTypeService.create(eventId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(withAllLinks(created));
    }

    @PutMapping("/{id}")
    public EntityModel<TicketTypeResponse> update(
            @PathVariable Long eventId,
            @PathVariable Long id,
            @Valid @RequestBody TicketTypeRequest request) {
        TicketTypeResponse updated = ticketTypeService.update(eventId, id, request);
        return withAllLinks(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long eventId, @PathVariable Long id) {
        ticketTypeService.delete(eventId, id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<TicketTypeResponse> withAllLinks(TicketTypeResponse type) {
        EntityModel<TicketTypeResponse> body = withSelfAndClaimLinks(type);
        body.add(linkTo(EventController.class).slash(type.eventId()).withRel(LinkRelations.EVENT));
        body.add(linkTo(TicketTypeController.class, type.eventId())
                .withRel(LinkRelations.TICKET_TYPES));
        return body;
    }

    private EntityModel<TicketTypeResponse> withSelfAndClaimLinks(TicketTypeResponse type) {
        EntityModel<TicketTypeResponse> body = EntityModel.of(type);
        body.add(linkTo(TicketTypeController.class, type.eventId()).slash(type.id()).withSelfRel());
        if (claimService.canClaim(type)) {
            body.add(linkTo(ClaimController.class, type.eventId())
                    .withRel(LinkRelations.CLAIM_TICKET));
        }
        return body;
    }
}
