package com.pi.deliveryservice.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class CourierAssignmentResult {
    private Long orderId;
    private Long deliveryId;
    private boolean assigned;
    private String courierCin;
    private String reason;
}
