package com.frontline.tickets.dto;

import java.math.BigDecimal;
import org.springframework.hateoas.server.core.Relation;

@Relation(collectionRelation = "ticket-types")
public record TicketTypeResponse(
        Long id,
        Long eventId,
        String name,
        BigDecimal price,
        int capacity) {}
