
package com.examguard.question;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findAllByOrderByIdDesc();

    List<Question> findBySubject_IdOrderByIdDesc(Long subjectId);

    List<Question> findByCreatedBy_IdOrderByIdDesc(Long userId);

    List<Question> findByActiveTrueOrderByIdDesc();

    boolean existsBySubject_Id(Long subjectId);

    @Query("""
        SELECT DISTINCT q
        FROM Question q
        LEFT JOIN FETCH q.options
        JOIN FETCH q.subject
        JOIN FETCH q.createdBy
        WHERE q.id = :id
    """)
    Optional<Question> findByIdWithDetails(@Param("id") Long id);

    @Query("""
        SELECT DISTINCT q
        FROM Question q
        LEFT JOIN FETCH q.options
        JOIN FETCH q.subject
        JOIN FETCH q.createdBy
        ORDER BY q.id DESC
    """)
    List<Question> findAllWithDetails();
}
