package com.overmild.mugs.services;

import com.overmild.mugs.exceptions.InvalidRequestException;

/** Small helpers for cleaning text input before it is stored. */
final class Inputs {

    private Inputs() {
    }

    /** Trims the value and rejects one that is only whitespace. */
    static String requiredText(String field, String value) {
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidRequestException(field, "must not be blank");
        }
        return trimmed;
    }

    /** Trims the value; an empty string clears the field. */
    static String optionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
