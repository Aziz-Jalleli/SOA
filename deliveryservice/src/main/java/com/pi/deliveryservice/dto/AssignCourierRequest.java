package com.pi.deliveryservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** CIN of the courier to assign. No call to CourtierService: the CIN is simply stored. */
public record AssignCourierRequest(
        @NotBlank(message = "courierCin is required")
        @Size(max = 20, message = "courierCin must not exceed 20 characters")
        String courierCin
) {
}
