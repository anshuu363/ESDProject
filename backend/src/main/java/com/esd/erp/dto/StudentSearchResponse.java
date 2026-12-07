package com.esd.erp.dto;

/** One row of the "search graduates by year + name" result. */
public record StudentSearchResponse(
        Integer studentId,
        String rollNumber,
        String firstName,
        String lastName,
        String email,
        Integer graduationYear,
        String domain,
        String specialisation,
        String photographPath,
        boolean alreadyRegistered
) {
}
