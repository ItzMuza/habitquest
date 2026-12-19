package com.habitquest.api;

/** A request the user can fix (wrong answers format, bad input). Becomes HTTP 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
