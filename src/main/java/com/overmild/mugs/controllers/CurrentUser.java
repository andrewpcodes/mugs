package com.overmild.mugs.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** Reads the caller's identity from the Supabase JWT. */
final class CurrentUser {

    private CurrentUser() {
    }

    static UUID ownerId(Jwt jwt) {
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token subject is not a user id");
        }
    }

    static String email(Jwt jwt) {
        return jwt.getClaimAsString("email");
    }
}
