package com.pi.paymentservice.dto;

import com.pi.paymentservice.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(Long id, Long orderId, Long customerId, BigDecimal amount,
                              String method, PaymentStatus status, LocalDateTime requestedAt) { }
