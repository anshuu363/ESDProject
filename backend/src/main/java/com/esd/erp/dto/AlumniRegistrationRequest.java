package com.esd.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** Body of POST /api/alumni */
public record AlumniRegistrationRequest(
        @NotNull(message = "Student must be selected from the search result")
        @Positive(message = "Student id must be positive")
        Integer studentId,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        @Size(max = 100, message = "Email must be at most 100 characters")
        String email,

        @NotBlank(message = "Contact number is required")
        @Pattern(regexp = "^\\+?[0-9]{10,14}$",
                message = "Contact number must have 10 to 14 digits (optional leading +)")
        String contactNumber,

        @Size(max = 10, message = "At most 10 education entries are allowed")
        List<@Valid @NotNull(message = "Education entry cannot be null") AlumniEducationRequest> educations,

        @Size(max = 20, message = "At most 20 organisation entries are allowed")
        List<@Valid @NotNull(message = "Organisation entry cannot be null") AlumniOrganisationRequest> organisations
) {
}
