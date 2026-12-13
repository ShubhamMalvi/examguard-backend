
package com.examguard.exam;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findAllByOrderByIdDesc();

    List<Exam> findByInstitution_IdOrderByIdDesc(Long institutionId);

    List<Exam> findBySubject_IdOrderByIdDesc(Long subjectId);

    List<Exam> findByCreatedBy_IdOrderByIdDesc(Long userId);

    List<Exam> findByStatusOrderByIdDesc(ExamStatus status);

    @Query("""
        SELECT e
        FROM Exam e
        JOIN FETCH e.institution
        JOIN FETCH e.subject
        JOIN FETCH e.createdBy
        WHERE e.id = :id
    """)
    Optional<Exam> findByIdWithDetails(@Param("id") Long id);

    @Query("""
        SELECT e
        FROM Exam e
        JOIN FETCH e.institution
        JOIN FETCH e.subject
        JOIN FETCH e.createdBy
        ORDER BY e.id DESC
    """)
    List<Exam> findAllWithDetails();
}
