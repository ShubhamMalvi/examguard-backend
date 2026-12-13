
package com.examguard.result;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.examguard.result.dto.ExamResultResponse;
import com.examguard.result.dto.ManualAnswerResponse;
import com.examguard.result.dto.ManualEvaluationRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/results")
public class ResultController {

    private final ResultService resultService;

    public ResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    @PostMapping("/attempts/{attemptId}/evaluate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @ResponseStatus(HttpStatus.OK)
    public ExamResultResponse evaluateAttempt(
            @PathVariable Long attemptId
    ) {
        return resultService.evaluateAttempt(attemptId);
    }

    @GetMapping("/attempts/{attemptId}/manual-answers")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<ManualAnswerResponse> getManualAnswers(
            @PathVariable Long attemptId
    ) {
        return resultService.getManualAnswers(attemptId);
    }

    @PutMapping("/attempts/{attemptId}/answers/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @ResponseStatus(HttpStatus.OK)
    public ExamResultResponse reviewManualAnswer(
            @PathVariable Long attemptId,
            @Valid @RequestBody ManualEvaluationRequest request
    ) {
        return resultService.reviewManualAnswer(attemptId, request);
    }

    @GetMapping("/manage")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<ExamResultResponse> getManageableResults() {
        return resultService.getManageableResults();
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ExamResultResponse> getMyResults() {
        return resultService.getMyResults();
    }

    @GetMapping("/{resultId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ExamResultResponse getResult(
            @PathVariable Long resultId
    ) {
        return resultService.getResult(resultId);
    }

    @PostMapping("/{resultId}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ExamResultResponse publishResult(
            @PathVariable Long resultId
    ) {
        return resultService.publishResult(resultId);
    }

    // ADMIN ONLY: DELETE ONE EXAM RESULT

    @DeleteMapping("/{resultId}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteResult(
            @PathVariable Long resultId
    ) {
        resultService.deleteResult(resultId);
    }
}
