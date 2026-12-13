
package com.examguard.institution.dto;

import java.time.LocalDateTime;

public record InstitutionResponse(

    Long id,
    String name,
    String code,
    String email,
    String phone,
    String address,
    boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {
}
