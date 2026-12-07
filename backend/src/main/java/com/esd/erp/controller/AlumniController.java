package com.esd.erp.controller;

import com.esd.erp.dto.AlumniRegistrationRequest;
import com.esd.erp.dto.AlumniResponse;
import com.esd.erp.security.CurrentUser;
import com.esd.erp.service.AlumniService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** Alumni registration endpoints for both roles (USER registers self, ADMIN anyone). */
@RestController
@RequestMapping("/api/alumni")
@RequiredArgsConstructor
@Validated
public class AlumniController {

    private final AlumniService alumniService;

    /** POST /api/alumni - register a graduate as alumni */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public AlumniResponse register(@Valid @RequestBody AlumniRegistrationRequest request,
                                   Authentication authentication) {
        return alumniService.register(request, CurrentUser.from(authentication));
    }

    /** GET /api/alumni/me - profile of the logged-in alumnus */
    @GetMapping("/me")
    public AlumniResponse myProfile(Authentication authentication) {
        return alumniService.getMyProfile(CurrentUser.from(authentication));
    }

    /** GET /api/alumni/{id} - ADMIN: any profile, USER: only own profile */
    @GetMapping("/{id}")
    public AlumniResponse getById(@PathVariable("id") @Positive(message = "Id must be positive") Integer id,
                                  Authentication authentication) {
        return alumniService.getById(id, CurrentUser.from(authentication));
    }
}
