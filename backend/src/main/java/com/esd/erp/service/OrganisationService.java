package com.esd.erp.service;

import com.esd.erp.dto.OrganisationResponse;
import com.esd.erp.mapper.AlumniMapper;
import com.esd.erp.repository.OrganisationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Supplies the organisation drop-down. */
@Service
@RequiredArgsConstructor
public class OrganisationService {

    private final OrganisationRepository organisationRepository;
    private final AlumniMapper mapper;

    @Transactional(readOnly = true)
    public List<OrganisationResponse> getAll() {
        return organisationRepository.findAllByOrderByNameAsc().stream().map(mapper::toResponse).toList();
    }
}
