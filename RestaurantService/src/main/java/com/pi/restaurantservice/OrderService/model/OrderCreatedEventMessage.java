package com.pi.restaurantservice.OrderService.model;
import lombok.*;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class OrderCreatedEventMessage {
    private Long orderId;
    private Long restaurantId;
    private List<Long> menuIds;
}