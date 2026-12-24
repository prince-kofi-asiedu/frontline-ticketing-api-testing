package com.frontline.tickets.exception;

public class EventStartedException extends RuntimeException {
    public EventStartedException(Long eventId) {
        super("Event " + eventId + " has already started, so ticket sales are closed");
    }
}
