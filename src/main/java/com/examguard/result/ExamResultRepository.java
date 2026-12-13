
package com.examguard.result;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamResultRepository
        extends JpaRepository<ExamResult, Long> {

    Optional<ExamResult> findByAttempt_Id(Long attemptId);

    List<ExamResult> findAllByOrderByIdDesc();

    List<ExamResult> findByAttempt_Assignment_Student_IdOrderByIdDesc(
            Long studentId
    );

    List<ExamResult> findByAttempt_Assignment_Exam_CreatedBy_IdOrderByIdDesc(
            Long teacherId
    );

    boolean existsByAttempt_Assignment_Exam_Id(Long examId);
}
