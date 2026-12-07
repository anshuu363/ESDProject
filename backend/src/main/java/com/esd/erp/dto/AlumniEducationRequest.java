package com.esd.erp.dto;

import jakarta.validation.constraints.*;

/** Further educational qualification entered during registration. */
public record AlumniEducationRequest(
        @NotBlank(message = "Degree is required")
        @Size(max = 100, message = "Degree must be at most 100 characters")
        String degree,

        @NotBlank(message = "College name is required")
        @Size(max = 150, message = "College name must be at most 150 characters")
        String collegeName,

        @NotNull(message = "Joining year is required")
        @Min(value = 1950, message = "Joining year must be 1950 or later")
        @Max(value = 2100, message = "Joining year must be 2100 or earlier")
        Integer joiningYear,

        @NotNull(message = "Passing year is required")
        @Min(value = 1950, message = "Passing year must be 1950 or later")
        @Max(value = 2100, message = "Passing year must be 2100 or earlier")
        Integer passingYear,

        @Size(max = 255, message = "Address must be at most 255 characters")
        String address
) {
}
