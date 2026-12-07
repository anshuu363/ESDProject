package com.esd.erp.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Maps table "alumni_education" (UML class Alumni_Education). */
@Entity
@Table(name = "alumni_education")
@Getter
@Setter
@NoArgsConstructor
public class AlumniEducation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    /** FK1 alumni_id -> alumni.id */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_id", nullable = false)
    private Alumni alumni;

    @Column(name = "degree", nullable = false, length = 100)
    private String degree;

    @Column(name = "passing_year", nullable = false)
    private Integer passingYear;

    @Column(name = "joining_year", nullable = false)
    private Integer joiningYear;

    @Column(name = "college_name", nullable = false, length = 150)
    private String collegeName;

    @Column(name = "address")
    private String address;
}
