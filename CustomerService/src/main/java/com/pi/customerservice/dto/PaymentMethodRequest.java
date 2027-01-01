package com.pi.customerservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PaymentMethodRequest(@NotBlank @Size(max = 30) String method) { }
