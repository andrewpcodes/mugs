package com.overmild.mugs.exceptions;

/** The resource does not exist or belongs to someone else; both are reported as 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
