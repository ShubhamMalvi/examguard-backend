
package com.examguard.question;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.examguard.question.dto.QuestionRequest;
import com.examguard.question.dto.QuestionResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/v1/questions")
@Validated
@PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    public ResponseEntity<QuestionResponse> createQuestion(
        @Valid @RequestBody QuestionRequest request
    ) {

        QuestionResponse response =
            questionService.createQuestion(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    @GetMapping
    public ResponseEntity<List<QuestionResponse>> getAllQuestions() {

        return ResponseEntity.ok(
            questionService.getAllQuestions()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<QuestionResponse> getQuestionById(
        @PathVariable @Positive Long id
    ) {

        return ResponseEntity.ok(
            questionService.getQuestionById(id)
        );
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<List<QuestionResponse>> getQuestionsBySubject(
        @PathVariable @Positive Long subjectId
    ) {

        return ResponseEntity.ok(
            questionService.getQuestionsBySubject(subjectId)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<QuestionResponse> updateQuestion(
        @PathVariable @Positive Long id,
        @Valid @RequestBody QuestionRequest request
    ) {

        return ResponseEntity.ok(
            questionService.updateQuestion(id, request)
        );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<QuestionResponse> updateQuestionStatus(
        @PathVariable @Positive Long id,
        @RequestParam boolean active
    ) {

        return ResponseEntity.ok(
            questionService.updateQuestionStatus(id, active)
        );
    }
}
