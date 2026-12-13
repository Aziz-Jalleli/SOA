package com.pi.OrderService.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryDto {
    private Long id;
    private Long orderId;
    private Long ticketId;
    private Long restaurantId;
    private Long consumerId;
    private String deliveryAddress;
    private String courierCin;
    private DeliveryStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime assignedAt;
    private LocalDateTime pickedUpTime;
    private LocalDateTime deliveredTime;
}
