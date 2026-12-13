
package com.examguard.assignment;

import java.util.List;

public record AssignmentBatchResponse(
    String message,
    int assignedCount,
    int alreadyAssignedCount,
    List<Long> assignedStudentIds,
    List<Long> alreadyAssignedStudentIds
) {}
