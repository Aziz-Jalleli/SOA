package com.pi.deliveryservice.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class CourierAssignmentRequest {
    private Long orderId;
    private Long deliveryId;
}
