package edu.uqu.hub.api;

/** A request that clashes with data that already exists (for example rating the same session twice): HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
