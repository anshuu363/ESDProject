package com.esd.erp.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Maps table "alumni_organisation" (UML class Alumni_Organisation). */
@Entity
@Table(name = "alumni_organisation")
@Getter
@Setter
@NoArgsConstructor
public class AlumniOrganisation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    /** FK1 organisation -> organisations.id */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organisation", nullable = false)
    private Organisation organisation;

    /** FK2 alumni_id -> alumni.id */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_id", nullable = false)
    private Alumni alumni;

    @Column(name = "position", nullable = false, length = 100)
    private String position;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    /** null => currently working in this organisation */
    @Column(name = "leaving_date")
    private LocalDate leavingDate;
}
