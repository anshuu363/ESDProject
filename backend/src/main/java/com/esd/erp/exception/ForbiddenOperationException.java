package com.esd.erp.exception;

/** -> HTTP 403 when a logged-in user tries to act on data that is not theirs. */
public class ForbiddenOperationException extends RuntimeException {
    public ForbiddenOperationException(String message) {
        super(message);
    }
}
