package com.esd.erp.exception;

/** -> HTTP 409 (e.g. student already registered as alumni) */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
