
package com.examguard.proctoring.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.examguard.proctoring.ProctoringEvent;

public interface ProctoringEventRepository
        extends JpaRepository<ProctoringEvent, Long> {

    List<ProctoringEvent> findByProctorSession_IdOrderByOccurredAtDesc(
        Long sessionId
    );

    List<ProctoringEvent> findByReviewedFalseOrderByOccurredAtDesc();

    List<ProctoringEvent>
        findByProctorSession_Proctor_IdAndReviewedFalseOrderByOccurredAtDesc(
            Long proctorId
        );

    // TEACHER: View unreviewed events from own examinations
    List<ProctoringEvent>
        findByProctorSession_Attempt_Assignment_Exam_CreatedBy_IdAndReviewedFalseOrderByOccurredAtDesc(
            Long teacherId
        );

    // TEACHER: View events from a particular session belonging to own exam
    List<ProctoringEvent>
        findByProctorSession_IdAndProctorSession_Attempt_Assignment_Exam_CreatedBy_IdOrderByOccurredAtDesc(
            Long sessionId,
            Long teacherId
        );
}
