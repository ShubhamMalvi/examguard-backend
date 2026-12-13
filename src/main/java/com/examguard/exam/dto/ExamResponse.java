
package com.examguard.exam.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import com.examguard.exam.ExamStatus;

public record ExamResponse(

    Long id,

    Long institutionId,

    String institutionName,

    Long subjectId,

    String subjectName,

    Long createdById,

    String createdByName,

    String title,

    String description,

    Integer durationMinutes,

    BigDecimal totalMarks,

    LocalDateTime startTime,

    LocalDateTime endTime,

    BigDecimal passMarks,

    boolean randomizeQuestions,

    boolean randomizeOptions,

    boolean negativeMarking,

    boolean webcamRequired,

    ExamStatus status,

    List<ExamQuestionResponse> questions,

    Instant createdAt,

    Instant updatedAt

) {
}
