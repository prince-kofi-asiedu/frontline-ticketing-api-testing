package com.frontline.tickets.model;

import java.time.LocalDateTime;

public record Event(Long id, String name, String venue, LocalDateTime startsAt) {}
