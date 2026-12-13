package com.pi.OrderService.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class DeliverySetupRequest {
    private Long orderId;
    private Long ticketId;
    private Long restaurantId;
    private Long consumerId;
    private String deliveryAddress;
}
