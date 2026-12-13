package com.pi.OrderService.deliveryservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class DeliveryResponseEventMessage {
    private Long orderId;
    private Long deliveryId;
    private boolean exists;
}