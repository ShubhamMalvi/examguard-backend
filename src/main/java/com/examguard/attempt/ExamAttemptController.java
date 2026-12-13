
package com.examguard.attempt;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.examguard.attempt.dto.SaveAnswerRequest;
import com.examguard.attempt.dto.StartAttemptResponse;
import com.examguard.attempt.dto.SubmitAttemptResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/attempts")
@PreAuthorize("hasRole('STUDENT')")
public class ExamAttemptController {

    private final ExamAttemptService attemptService;

    public ExamAttemptController(ExamAttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @PostMapping("/assignments/{assignmentId}/start")
    @ResponseStatus(HttpStatus.CREATED)
    public StartAttemptResponse startAttempt(
            @PathVariable Long assignmentId
    ) {
        return attemptService.startAttempt(assignmentId);
    }

    @GetMapping("/{attemptId}")
    public StartAttemptResponse getAttempt(
            @PathVariable Long attemptId
    ) {
        return attemptService.getAttempt(attemptId);
    }

    @PutMapping("/{attemptId}/answer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveAnswer(
            @PathVariable Long attemptId,
            @Valid @RequestBody SaveAnswerRequest request
    ) {
        attemptService.saveAnswer(attemptId, request);
    }

    @PostMapping("/{attemptId}/submit")
    public SubmitAttemptResponse submitAttempt(
            @PathVariable Long attemptId
    ) {
        return attemptService.submitAttempt(attemptId);
    }
}
