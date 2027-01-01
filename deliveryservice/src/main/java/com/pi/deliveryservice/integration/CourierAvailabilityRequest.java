package com.pi.deliveryservice.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class CourierAvailabilityRequest {
    private String courierCin;
    private boolean available;
}
