package com.frontline.tickets.model;

import java.math.BigDecimal;

public record TicketType(Long id, Long eventId, String name, BigDecimal price, int capacity) {}
