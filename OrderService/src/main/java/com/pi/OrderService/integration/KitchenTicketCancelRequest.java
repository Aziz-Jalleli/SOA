package com.pi.OrderService.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class KitchenTicketCancelRequest {
    private Long orderId;
    private Long ticketId;
    private String reason;
}
