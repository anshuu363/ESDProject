package com.esd.erp.dto;

/** One row of the admin "all alumni" table. */
public record AlumniSummaryResponse(
        Integer id,
        String rollNumber,
        String name,
        Integer graduationYear,
        String domain,
        String email,
        String contactNumber
) {
}
