package com.pi.menuservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class MenuValidationResult {
    private Long orderId;
    private Long restaurantId;
    private boolean available;
    private String why;
}
