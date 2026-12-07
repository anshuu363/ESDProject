package com.esd.erp.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** Organisation worked / working for, selected from the drop-down. */
public record AlumniOrganisationRequest(
        @NotNull(message = "Organisation must be selected")
        @Positive(message = "Organisation id must be positive")
        Integer organisationId,

        @NotBlank(message = "Position is required")
        @Size(max = 100, message = "Position must be at most 100 characters")
        String position,

        @NotNull(message = "Joining date is required")
        @PastOrPresent(message = "Joining date cannot be in the future")
        LocalDate joiningDate,

        /* null = currently working there */
        @PastOrPresent(message = "Leaving date cannot be in the future")
        LocalDate leavingDate
) {
}
