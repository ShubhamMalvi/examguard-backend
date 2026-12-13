package com.examguard.attempt;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentAnswerRepository
        extends JpaRepository<StudentAnswer, Long> {

    Optional<StudentAnswer> findByAttemptQuestion_Id(Long attemptQuestionId);

    List<StudentAnswer> findByAttemptQuestion_Attempt_Id(Long attemptId);
}