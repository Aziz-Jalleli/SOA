package com.pi.OrderService.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class DeliverySetupResult {
    private Long orderId;
    private Long deliveryId;
    private boolean created;
    private String status;
    private String reason;
}
