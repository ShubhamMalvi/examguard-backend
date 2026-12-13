
package com.examguard.subject.dto;

import java.time.LocalDateTime;

public record SubjectResponse(

    Long id,
    Long institutionId,
    String institutionName,
    String name,
    String code,
    String description,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {
}
