package com.frontline.tickets;

final class Endpoints {

    static final String EVENTS = "/api/events";
    static final String EVENT = EVENTS + "/{eventId}";
    static final String TICKET_TYPES = EVENT + "/ticket-types";
    static final String TICKET_TYPE = TICKET_TYPES + "/{id}";
    static final String CLAIMS = EVENT + "/claims";
    static final String CLAIM = CLAIMS + "/{id}";

    private Endpoints() {}

    /** Fills the values in braces, in order. fill(CLAIM, 2, 7) gives /api/events/2/claims/7. */
    static String fill(String path, Object... values) {
        String filled = path;
        for (Object value : values) {
            filled = filled.replaceFirst("\\{[^}]+}", value.toString());
        }
        return filled;
    }
}
