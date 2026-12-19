package com.gym.exception;

/** Thrown when a login attempt fails; the message is safe to show on the login screen. */
public class AuthenticationException extends Exception {
    /** Which field the problem is about, so the screen can highlight it. */
    public enum Field { USERNAME, PASSWORD, NONE }

    private final Field field;

    public AuthenticationException(String message, Field field) {
        super(message);
        this.field = field;
    }

    public Field getField() { return field; }
}
