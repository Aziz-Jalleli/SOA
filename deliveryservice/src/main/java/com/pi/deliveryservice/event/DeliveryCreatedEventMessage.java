package com.pi.deliveryservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class DeliveryCreatedEventMessage {
    private Long orderId;
    private Long deliveryId;
}