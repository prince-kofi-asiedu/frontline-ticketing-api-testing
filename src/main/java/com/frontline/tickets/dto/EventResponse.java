package com.frontline.tickets.dto;

import java.time.LocalDateTime;
import org.springframework.hateoas.server.core.Relation;

@Relation(collectionRelation = "events")
public record EventResponse(Long id, String name, String venue, LocalDateTime startsAt) {}
