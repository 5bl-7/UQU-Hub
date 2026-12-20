package edu.uqu.hub.security;

/** Single source of truth for the password policy used by registration and admin account creation. */
public final class PasswordRules {
    /** At least one letter (any language) and at least one digit. Length is enforced separately with @Size. */
    public static final String REGEX = "^(?=.*\\p{L})(?=.*\\d).+$";
    public static final String MESSAGE = "Password must contain at least one letter and one digit";

    private PasswordRules() {}
}
