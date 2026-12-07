package com.esd.erp.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps table "alumni" (UML class Alumni).
 * Aggregate root: education and organisation rows are saved / deleted with it (cascade).
 */
@Entity
@Table(name = "alumni")
@Getter
@Setter
@NoArgsConstructor
public class Alumni {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "contact_number", nullable = false, length = 15)
    private String contactNumber;

    /** FK1 student_id -> students.student_id (one student => at most one alumni row). */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, unique = true)
    private Student student;

    @OneToMany(mappedBy = "alumni", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("joiningYear ASC")
    private List<AlumniEducation> educations = new ArrayList<>();

    @OneToMany(mappedBy = "alumni", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("joiningDate ASC")
    private List<AlumniOrganisation> organisations = new ArrayList<>();

    public void addEducation(AlumniEducation education) {
        education.setAlumni(this);
        educations.add(education);
    }

    public void addOrganisation(AlumniOrganisation organisation) {
        organisation.setAlumni(this);
        organisations.add(organisation);
    }
}
