
package com.examguard.attempt;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamAttemptRepository
        extends JpaRepository<ExamAttempt, Long> {

    List<ExamAttempt> findByAssignment_Student_IdOrderByIdDesc(
            Long studentId
    );

    Optional<ExamAttempt> findByAssignment_IdAndAttemptNumber(
            Long assignmentId,
            Integer attemptNumber
    );

    Optional<ExamAttempt> findFirstByAssignment_IdOrderByAttemptNumberDesc(
            Long assignmentId
    );

    boolean existsByAssignment_IdAndStatus(
            Long assignmentId,
            AttemptStatus status
    );

    boolean existsByAssignment_Exam_Id(Long examId);
}
