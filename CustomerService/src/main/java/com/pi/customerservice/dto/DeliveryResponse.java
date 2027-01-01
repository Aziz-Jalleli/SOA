package com.pi.customerservice.dto;

import java.time.LocalDateTime;

public record DeliveryResponse(Long id, Long orderId, Long ticketId, Long restaurantId, Long consumerId,
                               String deliveryAddress, String courierCin, String status,
                               LocalDateTime createdAt, LocalDateTime assignedAt,
                               LocalDateTime pickedUpTime, LocalDateTime deliveredTime) { }
