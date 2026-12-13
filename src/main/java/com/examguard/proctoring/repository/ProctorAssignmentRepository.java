
package com.examguard.proctoring.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.examguard.proctoring.ProctorAssignment;

public interface ProctorAssignmentRepository
        extends JpaRepository<ProctorAssignment, Long> {

    List<ProctorAssignment> findByProctor_IdOrderByIdDesc(Long proctorId);

    List<ProctorAssignment> findByExam_IdOrderByIdDesc(Long examId);

    Optional<ProctorAssignment> findByExam_IdAndProctor_Id(
        Long examId,
        Long proctorId
    );

    boolean existsByExam_IdAndProctor_Id(
        Long examId,
        Long proctorId
    );
}
