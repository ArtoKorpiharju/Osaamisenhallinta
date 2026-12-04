package com.osaamisenhallinta.renewal.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** A request DTO for creating or updating a renewal plan. */
public record RenewalPlanRequestDto(
    @NotNull(message = "Renewal date is required")
        @FutureOrPresent(message = "Renewal date cannot be in the past")
        LocalDate renewalDate,
    String renewalComment) {}
