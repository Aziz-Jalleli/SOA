package com.pi.OrderService.model;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor
public class OrderResponseEventMessage {
    private Long orderId;
    private Long restaurantId;
    private boolean available;
    private String why;
}