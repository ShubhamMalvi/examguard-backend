
package com.examguard.question.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.examguard.question.Difficulty;
import com.examguard.question.QuestionType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class QuestionRequest {

    @NotNull(message = "Subject ID is required")
    @Positive(message = "Subject ID must be positive")
    private Long subjectId;

    @NotBlank(message = "Question text is required")
    @Size(max = 10000, message = "Question text cannot exceed 10000 characters")
    private String questionText;

    @NotNull(message = "Question type is required")
    private QuestionType questionType;

    @NotNull(message = "Difficulty is required")
    private Difficulty difficulty = Difficulty.MEDIUM;

    @NotNull(message = "Positive marks are required")
    @DecimalMin(value = "0.01", message = "Positive marks must be greater than zero")
    private BigDecimal positiveMarks = BigDecimal.ONE;

    @NotNull(message = "Negative marks are required")
    @DecimalMin(value = "0.00", message = "Negative marks cannot be negative")
    private BigDecimal negativeMarks = BigDecimal.ZERO;

    @Size(max = 10000, message = "Explanation cannot exceed 10000 characters")
    private String explanation;

    private String correctAnswer;

    @Valid
    @Size(max = 10, message = "A question cannot have more than 10 options")
    private List<QuestionOptionRequest> options = new ArrayList<>();

    public QuestionRequest() {
    }

    public Long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(Long subjectId) {
        this.subjectId = subjectId;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public QuestionType getQuestionType() {
        return questionType;
    }

    public void setQuestionType(QuestionType questionType) {
        this.questionType = questionType;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public BigDecimal getPositiveMarks() {
        return positiveMarks;
    }

    public void setPositiveMarks(BigDecimal positiveMarks) {
        this.positiveMarks = positiveMarks;
    }

    public BigDecimal getNegativeMarks() {
        return negativeMarks;
    }

    public void setNegativeMarks(BigDecimal negativeMarks) {
        this.negativeMarks = negativeMarks;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public List<QuestionOptionRequest> getOptions() {
        return options;
    }

    public void setOptions(List<QuestionOptionRequest> options) {
        this.options = options;
    }
}
