package com.esd.erp.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Maps table "students" (UML class Students). */
@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "student_id")
    private Integer studentId;

    @Column(name = "roll_number", nullable = false, unique = true, length = 20)
    private String rollNumber;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    /** Path of the photo on disk - photo is NOT stored as a BLOB. */
    @Column(name = "photograph_path")
    private String photographPath;

    @Column(name = "cgpa", precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(name = "total_credits")
    private Integer totalCredits;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    /** FK1 domain -> domains.domain_id */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "domain")
    private Domain domain;

    /** FK2 specialisation -> specialisation.specialisation_id */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "specialisation")
    private Specialisation specialisation;

    /** FK3 placement_id (Placement table is outside the scope of 8.2, kept as plain column). */
    @Column(name = "placement_id")
    private Integer placementId;

    public String getFullName() {
        return lastName == null ? firstName : firstName + " " + lastName;
    }
}
