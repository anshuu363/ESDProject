package com.esd.erp.controller;

import com.esd.erp.dto.AlumniSummaryResponse;
import com.esd.erp.service.AlumniService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** ADMIN (Outreach department) only: view all registered alumni and remove wrong registrations. */
@RestController
@RequestMapping("/api/admin/alumni")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class AdminAlumniController {

    private final AlumniService alumniService;

    @GetMapping
    public List<AlumniSummaryResponse> getAll() {
        return alumniService.getAll();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") @Positive(message = "Id must be positive") Integer id) {
        alumniService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
