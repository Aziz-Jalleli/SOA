package com.pi.courtierservice.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class CourierAssignmentRequest {
    private Long orderId;
    private Long deliveryId;
}
