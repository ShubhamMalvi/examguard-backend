
package com.examguard.exam;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamQuestionRepository
        extends JpaRepository<ExamQuestion, Long> {

    List<ExamQuestion> findByExam_IdOrderByQuestionOrderAsc(Long examId);

    boolean existsByExam_IdAndQuestion_Id(
        Long examId,
        Long questionId
    );

    void deleteByExam_Id(Long examId);

    long countByExam_Id(Long examId);
}
