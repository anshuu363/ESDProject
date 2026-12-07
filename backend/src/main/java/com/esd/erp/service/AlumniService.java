package com.esd.erp.service;

import com.esd.erp.dto.*;
import com.esd.erp.entity.Alumni;
import com.esd.erp.entity.Organisation;
import com.esd.erp.entity.Student;
import com.esd.erp.exception.BusinessValidationException;
import com.esd.erp.exception.DuplicateResourceException;
import com.esd.erp.exception.ForbiddenOperationException;
import com.esd.erp.exception.ResourceNotFoundException;
import com.esd.erp.mapper.AlumniMapper;
import com.esd.erp.repository.AlumniRepository;
import com.esd.erp.repository.OrganisationRepository;
import com.esd.erp.repository.StudentRepository;
import com.esd.erp.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Business logic of use case 8.2 - Alumni Registration.
 * All rules are checked here before anything is written, and the whole registration
 * (alumni + educations + organisations) is saved in ONE transaction.
 */
@Service
@RequiredArgsConstructor
public class AlumniService {

    /** Further education can be planned at most this many years ahead (e.g. ongoing PhD). */
    private static final int MAX_FUTURE_PASSING_YEARS = 7;

    private final AlumniRepository alumniRepository;
    private final StudentRepository studentRepository;
    private final OrganisationRepository organisationRepository;
    private final AlumniMapper mapper;
    private final Clock clock;

    @Transactional
    public AlumniResponse register(AlumniRegistrationRequest request, CurrentUser user) {
        Student student = studentRepository.findWithDetailsById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student with id " + request.studentId() + " not found"));

        // 1. Only graduated students can become alumni
        int currentYear = Year.now(clock).getValue();
        if (student.getGraduationYear() == null || student.getGraduationYear() > currentYear) {
            throw new BusinessValidationException(student.getFullName() + " (" + student.getRollNumber()
                    + ") has not graduated yet, so cannot be registered as alumni");
        }

        // 2. RBAC: a normal user may only register their own student record
        if (!user.admin() && !student.getEmail().equalsIgnoreCase(user.email())) {
            throw new ForbiddenOperationException("You can only register your own student record. "
                    + "The selected record does not belong to " + user.email());
        }

        // 3. A student can be registered only once
        if (alumniRepository.existsByStudentStudentId(student.getStudentId())) {
            throw new DuplicateResourceException(student.getFullName() + " (" + student.getRollNumber()
                    + ") is already registered as alumni");
        }
        if (alumniRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new DuplicateResourceException("Email " + request.email().trim()
                    + " is already used by another alumni");
        }

        List<AlumniEducationRequest> educations = Optional.ofNullable(request.educations()).orElse(List.of());
        List<AlumniOrganisationRequest> organisations = Optional.ofNullable(request.organisations()).orElse(List.of());

        validateEducations(educations, currentYear);
        Map<Integer, Organisation> organisationById = loadOrganisations(organisations);
        validateOrganisations(organisations, organisationById);

        Alumni alumni = mapper.toEntity(request, student);
        educations.forEach(e -> alumni.addEducation(mapper.toEntity(e)));
        organisations.forEach(o -> alumni.addOrganisation(
                mapper.toEntity(o, organisationById.get(o.organisationId()))));

        return mapper.toResponse(alumniRepository.save(alumni));
    }

    @Transactional(readOnly = true)
    public AlumniResponse getMyProfile(CurrentUser user) {
        Alumni alumni = alumniRepository.findByLoginEmail(user.email())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No alumni registration found for " + user.email() + ". Please register first."));
        return mapper.toResponse(alumni);
    }

    @Transactional(readOnly = true)
    public AlumniResponse getById(Integer id, CurrentUser user) {
        Alumni alumni = findAlumni(id);
        boolean owner = alumni.getStudent().getEmail().equalsIgnoreCase(user.email())
                || alumni.getEmail().equalsIgnoreCase(user.email());
        if (!user.admin() && !owner) {
            throw new ForbiddenOperationException("You can only view your own alumni profile");
        }
        return mapper.toResponse(alumni);
    }

    @Transactional(readOnly = true)
    public List<AlumniSummaryResponse> getAll() {
        return alumniRepository.findAllWithStudent().stream().map(mapper::toSummary).toList();
    }

    @Transactional
    public void delete(Integer id) {
        alumniRepository.delete(findAlumni(id));
    }

    // ------------------------------------------------------------------ helpers

    private Alumni findAlumni(Integer id) {
        return alumniRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alumni with id " + id + " not found"));
    }

    private void validateEducations(List<AlumniEducationRequest> educations, int currentYear) {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < educations.size(); i++) {
            AlumniEducationRequest e = educations.get(i);
            String row = "Education #" + (i + 1) + ": ";
            if (e.joiningYear() > e.passingYear()) {
                throw new BusinessValidationException(row + "joining year (" + e.joiningYear()
                        + ") cannot be after passing year (" + e.passingYear() + ")");
            }
            if (e.joiningYear() > currentYear) {
                throw new BusinessValidationException(row + "joining year cannot be in the future");
            }
            if (e.passingYear() > currentYear + MAX_FUTURE_PASSING_YEARS) {
                throw new BusinessValidationException(row + "passing year is too far in the future");
            }
            String key = e.degree().trim().toLowerCase() + "|" + e.collegeName().trim().toLowerCase()
                    + "|" + e.joiningYear();
            if (!seen.add(key)) {
                throw new BusinessValidationException(row + "duplicate education entry");
            }
        }
    }

    private Map<Integer, Organisation> loadOrganisations(List<AlumniOrganisationRequest> organisations) {
        Set<Integer> ids = organisations.stream().map(AlumniOrganisationRequest::organisationId)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Integer, Organisation> found = organisationRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Organisation::getId, Function.identity()));
        ids.stream().filter(id -> !found.containsKey(id)).findFirst().ifPresent(id -> {
            throw new BusinessValidationException("Organisation with id " + id
                    + " does not exist. Please select an organisation from the list.");
        });
        return found;
    }

    private void validateOrganisations(List<AlumniOrganisationRequest> organisations,
                                       Map<Integer, Organisation> organisationById) {
        Set<String> seen = new HashSet<>();
        int currentlyWorking = 0;
        for (int i = 0; i < organisations.size(); i++) {
            AlumniOrganisationRequest o = organisations.get(i);
            String row = "Organisation #" + (i + 1) + " (" + organisationById.get(o.organisationId()).getName() + "): ";
            if (o.leavingDate() != null && o.leavingDate().isBefore(o.joiningDate())) {
                throw new BusinessValidationException(row + "leaving date cannot be before joining date");
            }
            if (o.leavingDate() == null) {
                currentlyWorking++;
            }
            String key = o.organisationId() + "|" + o.position().trim().toLowerCase() + "|" + o.joiningDate();
            if (!seen.add(key)) {
                throw new BusinessValidationException(row + "duplicate organisation entry");
            }
        }
        if (currentlyWorking > 3) {
            throw new BusinessValidationException(
                    "At most 3 organisations can be marked as 'currently working'");
        }
    }
}
