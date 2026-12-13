package com.pi.OrderService.integration;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class KitchenTicketAcceptedEvent {
    private Long orderId;
    private Long ticketId;
    private LocalDateTime preparingTime;
}
