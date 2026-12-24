package com.frontline.tickets.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

import com.frontline.tickets.dto.ClaimRequest;
import com.frontline.tickets.dto.ClaimResponse;
import com.frontline.tickets.dto.ClaimResult;
import com.frontline.tickets.service.ClaimService;
import com.frontline.tickets.web.RequestHeaders;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/events/{eventId}/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping
    public CollectionModel<EntityModel<ClaimResponse>> list(@PathVariable Long eventId) {
        List<EntityModel<ClaimResponse>> claims = claimService.listForEvent(eventId).stream()
                .map(this::withSelfLink)
                .toList();
        return CollectionModel.of(claims, linkTo(ClaimController.class, eventId).withSelfRel())
                .add(nextSteps(eventId));
    }

    @GetMapping("/{id}")
    public EntityModel<ClaimResponse> get(@PathVariable Long eventId, @PathVariable Long id) {
        return withSelfLink(claimService.get(eventId, id)).add(nextSteps(eventId));
    }

    @PostMapping
    public ResponseEntity<EntityModel<ClaimResponse>> create(
            @PathVariable Long eventId,
            @RequestHeader(RequestHeaders.IDEMPOTENCY_KEY) String key,
            @Valid @RequestBody ClaimRequest request) {
        ClaimResult result = claimService.claim(eventId, key, request);
        EntityModel<ClaimResponse> body = withSelfLink(result.claim()).add(nextSteps(eventId));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(result.claim().id()).toUri();
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).location(location).body(body);
    }

    private EntityModel<ClaimResponse> withSelfLink(ClaimResponse claim) {
        return EntityModel.of(claim,
                linkTo(ClaimController.class, claim.eventId()).slash(claim.id()).withSelfRel());
    }

    private List<Link> nextSteps(Long eventId) {
        if (!claimService.canClaimForEvent(eventId)) {
            return List.of();
        }
        return List.of(
                linkTo(ClaimController.class, eventId).withRel(LinkRelations.CLAIM_TICKET),
                linkTo(TicketTypeController.class, eventId).withRel(LinkRelations.TICKET_TYPES));
    }
}
