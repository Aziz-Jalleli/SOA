package com.pi.OrderService.event;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor
public class OrderResponseEventMessage {
    private Long orderId;
    private Long restaurantId;
    private boolean available;
    private String why;
}