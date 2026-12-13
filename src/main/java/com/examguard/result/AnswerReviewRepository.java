
package com.examguard.result;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AnswerReviewRepository
        extends JpaRepository<AnswerReview, Long> {

    Optional<AnswerReview> findByStudentAnswer_Id(Long studentAnswerId);

    boolean existsByStudentAnswer_Id(Long studentAnswerId);
}
