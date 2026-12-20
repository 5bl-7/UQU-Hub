package edu.uqu.hub.security;

/** Thrown when an account is temporarily locked after repeated failed sign-ins (mapped to HTTP 429). */
public class TooManyAttemptsException extends RuntimeException {
    public TooManyAttemptsException(String message) {
        super(message);
    }
}
