package com.examguard.attempt;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AttemptQuestionRepository
        extends JpaRepository<AttemptQuestion, Long> {

    List<AttemptQuestion> findByAttempt_IdOrderByQuestionOrderAsc(
            Long attemptId);

    long countByAttempt_Id(Long attemptId);
}