package com.pi.OrderService.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class KitchenTicketRequest {
    private Long orderId;
    private Long restaurantId;
    private List<KitchenLineItem> lineItems;

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class KitchenLineItem {
        private Long idMenu;
        private Integer quantite;
    }
}
