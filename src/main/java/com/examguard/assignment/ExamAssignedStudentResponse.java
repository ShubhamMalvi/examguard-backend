
package com.examguard.assignment;

import java.time.Instant;

public record ExamAssignedStudentResponse(
    Long assignmentId,
    Long studentId,
    String firstName,
    String lastName,
    String username,
    String email,
    Instant assignedAt,
    AssignmentStatus assignmentStatus
) {}
