package com.frontline.tickets.exception;

public class SoldOutException extends RuntimeException {
    public SoldOutException(Long eventId, Long ticketTypeId) {
        super("Ticket type " + ticketTypeId + " is sold out for event " + eventId);
    }
}
