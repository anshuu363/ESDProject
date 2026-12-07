package com.esd.erp.repository;

import com.esd.erp.entity.Alumni;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AlumniRepository extends JpaRepository<Alumni, Integer> {

    boolean existsByStudentStudentId(Integer studentId);

    boolean existsByEmailIgnoreCase(String email);

    /** student ids (out of the given ones) that are already registered as alumni */
    @Query("SELECT a.student.studentId FROM Alumni a WHERE a.student.studentId IN :ids")
    List<Integer> findRegisteredStudentIds(@Param("ids") Collection<Integer> ids);

    /** The alumni record that belongs to a logged-in Google account. */
    @Query("""
            SELECT a FROM Alumni a
            WHERE LOWER(a.student.email) = LOWER(:email) OR LOWER(a.email) = LOWER(:email)
            """)
    Optional<Alumni> findByLoginEmail(@Param("email") String email);

    @Query("""
            SELECT a FROM Alumni a
            JOIN FETCH a.student s
            LEFT JOIN FETCH s.domain
            ORDER BY s.graduationYear DESC, s.firstName ASC
            """)
    List<Alumni> findAllWithStudent();
}
