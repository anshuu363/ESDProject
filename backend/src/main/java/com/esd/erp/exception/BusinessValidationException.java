package com.esd.erp.exception;

/** -> HTTP 400 for business-rule violations that bean validation cannot express. */
public class BusinessValidationException extends RuntimeException {
    public BusinessValidationException(String message) {
        super(message);
    }
}
