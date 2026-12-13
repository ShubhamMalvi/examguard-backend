
package com.examguard.assignment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ExamAssignmentRepository
        extends JpaRepository<ExamAssignment, Long> {

    List<ExamAssignment> findByExam_IdOrderByIdDesc(Long examId);

    List<ExamAssignment> findByStudent_IdOrderByIdDesc(Long studentId);

    Optional<ExamAssignment> findByExam_IdAndStudent_Id(
            Long examId,
            Long studentId
    );

    boolean existsByExam_IdAndStudent_Id(
            Long examId,
            Long studentId
    );

    boolean existsByExam_Id(Long examId);

    // Locks an assignment while its examination attempt is being started.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM ExamAssignment a WHERE a.id = :assignmentId")
    Optional<ExamAssignment> findByIdForUpdate(
            @Param("assignmentId") Long assignmentId
    );
}
