package com.frontline.tickets.exception;

public class InvalidIdempotencyKeyException extends RuntimeException {
    public InvalidIdempotencyKeyException() {
        super("The Idempotency-Key header must not be blank");
    }
}
