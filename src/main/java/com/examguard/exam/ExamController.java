
package com.examguard.exam;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.examguard.exam.dto.ExamRequest;
import com.examguard.exam.dto.ExamResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/exams")
@Validated
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    // CREATE EXAM

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamResponse createExam(
            @Valid @RequestBody ExamRequest request) {

        return examService.createExam(request);
    }

    // GET ALL EXAMS

    @GetMapping
    public List<ExamResponse> getAllExams() {

        return examService.getAllExams();
    }

    // GET EXAM BY ID

    @GetMapping("/{id}")
    public ExamResponse getExamById(@PathVariable Long id) {

        return examService.getExamById(id);
    }

    // UPDATE EXAM

    @PutMapping("/{id}")
    public ExamResponse updateExam(
            @PathVariable Long id,
            @Valid @RequestBody ExamRequest request) {

        return examService.updateExam(id, request);
    }

    // PUBLISH EXAM

    @PatchMapping("/{id}/publish")
    public ExamResponse publishExam(@PathVariable Long id) {

        return examService.publishExam(id);
    }

    // CANCEL EXAM

    @PatchMapping("/{id}/cancel")
    public ExamResponse cancelExam(@PathVariable Long id) {

        return examService.cancelExam(id);
    }

    // DELETE EXAM - ADMIN ONLY

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExam(@PathVariable Long id) {

        examService.deleteExam(id);
    }
}
