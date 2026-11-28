package com.dutydesk.execution.web;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/** The authenticated caller, taken from the verified JWT claims only. */
public record Caller(UUID id, String email, String fullName, String role) {

    public static Caller from(Jwt jwt) {
        return new Caller(UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("email"),
                jwt.getClaimAsString("name"), jwt.getClaimAsString("role"));
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    /** Guests read everything masked. */
    public boolean isGuest() {
        return "GUEST".equals(role);
    }
}
