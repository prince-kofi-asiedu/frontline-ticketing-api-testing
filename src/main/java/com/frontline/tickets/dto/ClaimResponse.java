package com.frontline.tickets.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import org.springframework.hateoas.server.core.Relation;

@Relation(collectionRelation = "claims")
public record ClaimResponse(
        Long id,
        Long eventId,
        String eventName,
        String venue,
        LocalDateTime startsAt,
        Long ticketTypeId,
        String ticketTypeName,
        BigDecimal price,
        String buyerName,
        Instant claimedAt) {}
