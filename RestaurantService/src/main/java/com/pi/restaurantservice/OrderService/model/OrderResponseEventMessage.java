package com.pi.restaurantservice.OrderService.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class OrderResponseEventMessage {
    private Long orderId;
    private Long restaurantId;
    private boolean available;
    private String why;
}