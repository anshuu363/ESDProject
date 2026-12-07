package com.esd.erp.repository;

import com.esd.erp.entity.Organisation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrganisationRepository extends JpaRepository<Organisation, Integer> {
    List<Organisation> findAllByOrderByNameAsc();
}
