package com.overmild.mugs.exceptions;

/** A request that passed schema validation but breaks a rule across fields, such as dates out of order. */
public class InvalidRequestException extends RuntimeException {
    private final String field;

    public InvalidRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
