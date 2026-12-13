package com.pi.deliveryservice.integration;

import com.pi.deliveryservice.entity.DeliveryStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeliverySetupResult {
    private Long orderId;
    private Long deliveryId;
    private boolean created;
    private DeliveryStatus status;
    private String reason;
}
