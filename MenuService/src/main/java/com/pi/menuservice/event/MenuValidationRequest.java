package com.pi.menuservice.event;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class MenuValidationRequest {
    private Long orderId;
    private Long restaurantId;
    private List<Long> menuIds;
}
