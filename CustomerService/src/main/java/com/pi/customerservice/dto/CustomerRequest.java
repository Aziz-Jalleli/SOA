package com.pi.customerservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(max = 30) String telephone,
        @NotBlank @Size(max = 255) String adresse) { }
