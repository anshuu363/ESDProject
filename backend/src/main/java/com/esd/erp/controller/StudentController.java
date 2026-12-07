package com.esd.erp.controller;

import com.esd.erp.dto.StudentSearchResponse;
import com.esd.erp.service.StudentService;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Search graduated students (step 1 of alumni registration). Any logged-in user. */
@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@Validated
public class StudentController {

    private final StudentService studentService;

    /** GET /api/students/graduates?year=2023&name=rahul */
    @GetMapping("/graduates")
    public List<StudentSearchResponse> searchGraduates(
            @RequestParam("year")
            @NotNull(message = "Graduation year is required")
            @Min(value = 1990, message = "Graduation year must be 1990 or later") Integer year,
            @RequestParam("name")
            @NotBlank(message = "Name is required")
            @Size(max = 100, message = "Name must be at most 100 characters") String name) {
        return studentService.searchGraduates(year, name);
    }

    /** GET /api/students/{id} - details shown on the registration form */
    @GetMapping("/{id}")
    public StudentSearchResponse getStudent(@PathVariable("id") @Positive(message = "Id must be positive") Integer id) {
        return studentService.getStudent(id);
    }
}
