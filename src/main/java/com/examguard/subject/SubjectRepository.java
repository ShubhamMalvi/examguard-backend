
package com.examguard.subject;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findAllByOrderByIdDesc();

    List<Subject> findByInstitution_IdOrderByIdDesc(Long institutionId);

    boolean existsByInstitution_IdAndCode(
        Long institutionId,
        String code
    );

    boolean existsByInstitution_IdAndCodeAndIdNot(
        Long institutionId,
        String code,
        Long id
    );

    boolean existsByInstitution_Id(Long institutionId);
}
