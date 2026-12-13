
package com.examguard.assignment;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/assignments")
@RequiredArgsConstructor
@Validated
public class AssignmentController {

    private final AssignmentService assignmentService;

    // STUDENT: GET MY ASSIGNMENTS

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<StudentAssignmentResponse> getMyAssignments() {

        return assignmentService.getMyAssignments();
    }

    // ADMIN / TEACHER: GET ACTIVE STUDENTS

    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<StudentOptionResponse> getStudents() {

        return assignmentService.getStudents();
    }

    // ADMIN / TEACHER: ASSIGN EXAM TO STUDENTS

    @PostMapping("/exams/{examId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentBatchResponse assignStudents(
            @PathVariable Long examId,
            @Valid @RequestBody AssignStudentsRequest request) {

        return assignmentService.assignStudents(examId, request);
    }

    // ADMIN / TEACHER: GET ASSIGNED STUDENTS

    @GetMapping("/exams/{examId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<ExamAssignedStudentResponse> getAssignedStudents(
            @PathVariable Long examId) {

        return assignmentService.getAssignedStudents(examId);
    }
}
