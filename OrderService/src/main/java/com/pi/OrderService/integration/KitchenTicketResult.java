package com.pi.OrderService.integration;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class KitchenTicketResult {
    private Long orderId;
    private Long ticketId;
    private boolean created;
    private String state;
    private String reason;
}
