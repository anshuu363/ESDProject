package com.esd.erp.repository;

import com.esd.erp.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Integer> {

    /**
     * Alumni search: students of a graduation year whose first name, last name
     * or full name contains the given text (case-insensitive).
     */
    @Query("""
            SELECT s FROM Student s
            LEFT JOIN FETCH s.domain
            LEFT JOIN FETCH s.specialisation
            WHERE s.graduationYear = :year
              AND ( LOWER(s.firstName) LIKE LOWER(CONCAT('%', :name, '%'))
                 OR LOWER(COALESCE(s.lastName, '')) LIKE LOWER(CONCAT('%', :name, '%'))
                 OR LOWER(CONCAT(s.firstName, ' ', COALESCE(s.lastName, ''))) LIKE LOWER(CONCAT('%', :name, '%')) )
            ORDER BY s.firstName, s.lastName
            """)
    List<Student> searchGraduates(@Param("year") Integer year, @Param("name") String name);

    @Query("""
            SELECT s FROM Student s
            LEFT JOIN FETCH s.domain
            LEFT JOIN FETCH s.specialisation
            WHERE s.studentId = :id
            """)
    Optional<Student> findWithDetailsById(@Param("id") Integer id);
}
