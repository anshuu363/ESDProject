package com.esd.erp.mapper;

import com.esd.erp.dto.*;
import com.esd.erp.entity.*;
import org.springframework.stereotype.Component;

/** Converts between entities and DTOs (keeps entities out of the REST layer). */
@Component
public class AlumniMapper {

    public Alumni toEntity(AlumniRegistrationRequest request, Student student) {
        Alumni alumni = new Alumni();
        alumni.setStudent(student);
        alumni.setEmail(request.email().trim().toLowerCase());
        alumni.setContactNumber(request.contactNumber().trim());
        return alumni;
    }

    public AlumniEducation toEntity(AlumniEducationRequest request) {
        AlumniEducation education = new AlumniEducation();
        education.setDegree(request.degree().trim());
        education.setCollegeName(request.collegeName().trim());
        education.setJoiningYear(request.joiningYear());
        education.setPassingYear(request.passingYear());
        education.setAddress(blankToNull(request.address()));
        return education;
    }

    public AlumniOrganisation toEntity(AlumniOrganisationRequest request, Organisation organisation) {
        AlumniOrganisation work = new AlumniOrganisation();
        work.setOrganisation(organisation);
        work.setPosition(request.position().trim());
        work.setJoiningDate(request.joiningDate());
        work.setLeavingDate(request.leavingDate());
        return work;
    }

    public AlumniResponse toResponse(Alumni alumni) {
        Student s = alumni.getStudent();
        AlumniResponse.StudentInfo studentInfo = new AlumniResponse.StudentInfo(
                s.getStudentId(), s.getRollNumber(), s.getFirstName(), s.getLastName(), s.getEmail(),
                s.getGraduationYear(), domainName(s), specialisationName(s));

        return new AlumniResponse(
                alumni.getId(),
                alumni.getEmail(),
                alumni.getContactNumber(),
                studentInfo,
                alumni.getEducations().stream()
                        .map(e -> new AlumniResponse.Education(e.getId(), e.getDegree(), e.getCollegeName(),
                                e.getJoiningYear(), e.getPassingYear(), e.getAddress()))
                        .toList(),
                alumni.getOrganisations().stream()
                        .map(o -> new AlumniResponse.Work(o.getId(), o.getOrganisation().getId(),
                                o.getOrganisation().getName(), o.getPosition(), o.getJoiningDate(),
                                o.getLeavingDate(), o.getLeavingDate() == null))
                        .toList());
    }

    public AlumniSummaryResponse toSummary(Alumni alumni) {
        Student s = alumni.getStudent();
        return new AlumniSummaryResponse(alumni.getId(), s.getRollNumber(), s.getFullName(),
                s.getGraduationYear(), domainName(s), alumni.getEmail(), alumni.getContactNumber());
    }

    public StudentSearchResponse toSearchResponse(Student s, boolean alreadyRegistered) {
        return new StudentSearchResponse(s.getStudentId(), s.getRollNumber(), s.getFirstName(), s.getLastName(),
                s.getEmail(), s.getGraduationYear(), domainName(s), specialisationName(s),
                s.getPhotographPath(), alreadyRegistered);
    }

    public OrganisationResponse toResponse(Organisation organisation) {
        return new OrganisationResponse(organisation.getId(), organisation.getName(), organisation.getAddress());
    }

    private static String domainName(Student s) {
        return s.getDomain() == null ? null : s.getDomain().getProgram() + " (" + s.getDomain().getBatch() + ")";
    }

    private static String specialisationName(Student s) {
        return s.getSpecialisation() == null ? null : s.getSpecialisation().getName();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
