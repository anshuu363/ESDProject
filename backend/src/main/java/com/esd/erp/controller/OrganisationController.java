package com.esd.erp.controller;

import com.esd.erp.dto.OrganisationResponse;
import com.esd.erp.service.OrganisationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Organisation drop-down values. Any logged-in user. */
@RestController
@RequestMapping("/api/organisations")
@RequiredArgsConstructor
public class OrganisationController {

    private final OrganisationService organisationService;

    @GetMapping
    public List<OrganisationResponse> getAll() {
        return organisationService.getAll();
    }
}
