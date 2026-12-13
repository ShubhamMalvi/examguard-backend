
package com.examguard.assignment;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignStudentsRequest(

    @NotEmpty(message = "Select at least one student")
    List<@NotNull @Positive Long> studentIds

) {}
