package com.esd.erp.dto;

import java.time.LocalDate;
import java.util.List;

/** Full alumni profile returned after registration / when viewing a profile. */
public record AlumniResponse(
        Integer id,
        String email,
        String contactNumber,
        StudentInfo student,
        List<Education> educations,
        List<Work> organisations
) {
    public record StudentInfo(Integer studentId, String rollNumber, String firstName, String lastName,
                              String studentEmail, Integer graduationYear, String domain,
                              String specialisation) {
    }

    public record Education(Integer id, String degree, String collegeName, Integer joiningYear,
                            Integer passingYear, String address) {
    }

    public record Work(Integer id, Integer organisationId, String organisationName, String position,
                       LocalDate joiningDate, LocalDate leavingDate, boolean currentlyWorking) {
    }
}
