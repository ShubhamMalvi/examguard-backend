
package com.examguard.subject;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.examguard.subject.dto.SubjectRequest;
import com.examguard.subject.dto.SubjectResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/v1/subjects")
@Validated
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    // ADMIN only: create subject
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse createSubject(
            @Valid @RequestBody SubjectRequest request) {

        return subjectService.createSubject(request);
    }

    // ADMIN and TEACHER: view all subjects
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<SubjectResponse> getAllSubjects() {

        return subjectService.getAllSubjects();
    }

    // ADMIN and TEACHER: view subject details
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public SubjectResponse getSubjectById(
            @PathVariable @Positive Long id) {

        return subjectService.getSubjectById(id);
    }

    // ADMIN and TEACHER: view subjects by institution
    @GetMapping("/institution/{institutionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<SubjectResponse> getSubjectsByInstitution(
            @PathVariable @Positive Long institutionId) {

        return subjectService.getSubjectsByInstitution(institutionId);
    }

    // ADMIN only: update subject
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public SubjectResponse updateSubject(
            @PathVariable @Positive Long id,
            @Valid @RequestBody SubjectRequest request) {

        return subjectService.updateSubject(id, request);
    }

    // ADMIN only: update subject status
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public SubjectResponse updateSubjectStatus(
            @PathVariable @Positive Long id,
            @RequestParam boolean active) {

        return subjectService.updateSubjectStatus(id, active);
    }
}
