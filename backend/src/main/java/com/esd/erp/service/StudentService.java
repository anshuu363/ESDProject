package com.esd.erp.service;

import com.esd.erp.dto.StudentSearchResponse;
import com.esd.erp.entity.Student;
import com.esd.erp.exception.BusinessValidationException;
import com.esd.erp.exception.ResourceNotFoundException;
import com.esd.erp.mapper.AlumniMapper;
import com.esd.erp.repository.AlumniRepository;
import com.esd.erp.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Step 1 of alumni registration: find the graduate by graduation year + name. */
@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final AlumniRepository alumniRepository;
    private final AlumniMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<StudentSearchResponse> searchGraduates(Integer graduationYear, String name) {
        int currentYear = Year.now(clock).getValue();
        if (graduationYear > currentYear) {
            throw new BusinessValidationException("Batch of " + graduationYear
                    + " has not graduated yet. Only graduated students (graduation year up to "
                    + currentYear + ") can register as alumni.");
        }
        String trimmed = name.trim();
        if (trimmed.length() < 2) {
            throw new BusinessValidationException("Please enter at least 2 characters of the name");
        }

        List<Student> students = studentRepository.searchGraduates(graduationYear, trimmed);
        if (students.isEmpty()) {
            return List.of();
        }
        Set<Integer> registered = new HashSet<>(alumniRepository.findRegisteredStudentIds(
                students.stream().map(Student::getStudentId).toList()));
        return students.stream()
                .map(s -> mapper.toSearchResponse(s, registered.contains(s.getStudentId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentSearchResponse getStudent(Integer studentId) {
        Student student = studentRepository.findWithDetailsById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student with id " + studentId + " not found"));
        return mapper.toSearchResponse(student, alumniRepository.existsByStudentStudentId(studentId));
    }
}
