
package com.examguard.proctoring.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.examguard.proctoring.ProctorSession;

public interface ProctorSessionRepository
        extends JpaRepository<ProctorSession, Long> {

    Optional<ProctorSession> findFirstByAttempt_IdAndStatusOrderByIdDesc(
        Long attemptId,
        String status
    );

    List<ProctorSession> findByProctor_IdAndStatusOrderByIdDesc(
        Long proctorId,
        String status
    );

    List<ProctorSession> findByAttempt_Assignment_Exam_IdOrderByIdDesc(
        Long examId
    );

    List<ProctorSession> findAllByOrderByIdDesc();
}
